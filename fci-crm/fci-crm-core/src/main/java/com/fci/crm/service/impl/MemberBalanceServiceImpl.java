package com.fci.crm.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.crm.constant.CrmConstants;
import com.fci.crm.constant.CrmErrors;
import com.fci.crm.dto.BalanceDtos.BalancePayCmd;
import com.fci.crm.dto.BalanceDtos.BalanceRecordQuery;
import com.fci.crm.dto.BalanceDtos.BalanceRecordVO;
import com.fci.crm.dto.BalanceDtos.BalanceRefundCmd;
import com.fci.crm.dto.BalanceDtos.BalanceVO;
import com.fci.crm.dto.BalanceDtos.RechargeCmd;
import com.fci.crm.entity.Member;
import com.fci.crm.entity.MemberBalance;
import com.fci.crm.entity.MemberBalanceRecord;
import com.fci.crm.mapper.MemberBalanceMapper;
import com.fci.crm.mapper.MemberBalanceRecordMapper;
import com.fci.crm.mapper.MemberMapper;
import com.fci.crm.security.OperatorContext;
import com.fci.crm.service.MemberBalanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 会员储值余额实现：账户余额为事实快照，流水为变动明细。
 *
 * <p>并发：账户更新走 {@code version} 乐观锁 CAS（version 不匹配重试），
 * 幂等：充值/支付/退款按 (member_id, change_type, ref_no) 唯一键 + 前置存在判断去重。</p>
 */
@Service
@RequiredArgsConstructor
public class MemberBalanceServiceImpl implements MemberBalanceService {

	private static final int CHANGE_RECHARGE = 1;

	private static final int CHANGE_PAY = 2;

	private static final int CHANGE_REFUND = 3;

	private static final int CHANGE_GIFT = 4;

	private static final int BALANCE_STATUS_ACTIVE = 1;

	private static final int MAX_CAS_RETRY = 3;

	private final MemberBalanceMapper balanceMapper;

	private final MemberBalanceRecordMapper recordMapper;

	private final MemberMapper memberMapper;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public BalanceVO recharge(Long memberId, RechargeCmd cmd) {
		requireActiveMember(memberId);
		BigDecimal amount = nvl(cmd.getAmount());
		BigDecimal gift = nvl(cmd.getGiftAmount());
		if (amount.signum() < 0 || gift.signum() < 0) {
			throw new BizException(ErrorCode.COMMON_400, "充值金额/赠送金额不能为负");
		}
		BigDecimal delta = amount.add(gift);
		if (delta.signum() <= 0) {
			throw new BizException(ErrorCode.COMMON_400, "充值金额与赠送金额之和必须大于0");
		}
		String refNo = cmd.getRefNo();
		if (existsRecord(memberId, CHANGE_RECHARGE, refNo)) {
			return getBalance(memberId);
		}

		MemberBalance current = getOrCreateAccount(memberId);
		for (int i = 0; i < MAX_CAS_RETRY; i++) {
			BigDecimal before = nvl(current.getBalance());
			int rows = balanceMapper.applyDelta(current.getId(), current.getVersion(), delta, delta);
			if (rows > 0) {
				LocalDateTime now = LocalDateTime.now();
				Long operator = resolveOperator(cmd.getOperatorEmpId());
				if (amount.signum() > 0) {
					insertRecord(memberId, CHANGE_RECHARGE, amount, before, before.add(amount), refNo, cmd.getRemark(),
							operator, now);
				}
				if (gift.signum() > 0) {
					insertRecord(memberId, CHANGE_GIFT, gift, before.add(amount), before.add(delta), refNo,
							cmd.getRemark(), operator, now);
				}
				return getBalance(memberId);
			}
			current = reload(current.getId());
		}
		throw new BizException(ErrorCode.COMMON_409, "储值账户并发更新，请重试");
	}

	@Override
	public BalanceVO getBalance(Long memberId) {
		requireMemberExists(memberId);
		MemberBalance account = findAccount(memberId);
		BalanceVO vo = new BalanceVO();
		vo.setMemberId(memberId);
		vo.setBalance(account == null ? BigDecimal.ZERO : nvl(account.getBalance()));
		vo.setTotalRecharge(account == null ? BigDecimal.ZERO : nvl(account.getTotalRecharge()));
		vo.setStatus(account == null ? BALANCE_STATUS_ACTIVE : account.getStatus());
		vo.setVersion(account == null ? 0 : account.getVersion());
		vo.setUpdateTime(account == null ? null : account.getUpdateTime());
		return vo;
	}

	@Override
	public PageResult<BalanceRecordVO> pageRecords(Long memberId, BalanceRecordQuery query) {
		requireMemberExists(memberId);
		Page<MemberBalanceRecord> page = recordMapper.selectPage(
				new Page<>(query.getCurrent(), query.getSize()),
				Wrappers.<MemberBalanceRecord>lambdaQuery()
					.eq(MemberBalanceRecord::getMemberId, memberId)
					.eq(query.getChangeType() != null, MemberBalanceRecord::getChangeType, query.getChangeType())
					.orderByDesc(MemberBalanceRecord::getId));
		List<BalanceRecordVO> records = page.getRecords().stream().map(this::toVO).toList();
		return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public BalanceVO pay(Long memberId, BalancePayCmd cmd) {
		requireActiveMember(memberId);
		BigDecimal amount = requirePositive(cmd.getAmount(), "支付金额");
		String refNo = cmd.getRefNo();
		if (existsRecord(memberId, CHANGE_PAY, refNo)) {
			return getBalance(memberId);
		}
		MemberBalance current = findAccount(memberId);
		if (current == null) {
			throw new BizException(CrmErrors.MBR_003, CrmErrors.MEMBER_BALANCE_NOT_ENOUGH);
		}
		for (int i = 0; i < MAX_CAS_RETRY; i++) {
			BigDecimal before = nvl(current.getBalance());
			BigDecimal after = before.subtract(amount);
			if (after.signum() < 0) {
				throw new BizException(CrmErrors.MBR_003, CrmErrors.MEMBER_BALANCE_NOT_ENOUGH);
			}
			int rows = balanceMapper.applyDelta(current.getId(), current.getVersion(), amount.negate(),
					BigDecimal.ZERO);
			if (rows > 0) {
				insertRecord(memberId, CHANGE_PAY, amount.negate(), before, after, refNo, cmd.getRemark(),
						resolveOperator(cmd.getOperatorEmpId()), LocalDateTime.now());
				return getBalance(memberId);
			}
			current = reload(current.getId());
		}
		throw new BizException(ErrorCode.COMMON_409, "储值账户并发更新，请重试");
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public BalanceVO refund(Long memberId, BalanceRefundCmd cmd) {
		requireActiveMember(memberId);
		BigDecimal amount = requirePositive(cmd.getAmount(), "退款金额");
		String refNo = cmd.getRefNo();
		if (existsRecord(memberId, CHANGE_REFUND, refNo)) {
			return getBalance(memberId);
		}
		MemberBalance current = getOrCreateAccount(memberId);
		for (int i = 0; i < MAX_CAS_RETRY; i++) {
			BigDecimal before = nvl(current.getBalance());
			BigDecimal after = before.add(amount);
			int rows = balanceMapper.applyDelta(current.getId(), current.getVersion(), amount, BigDecimal.ZERO);
			if (rows > 0) {
				insertRecord(memberId, CHANGE_REFUND, amount, before, after, refNo, cmd.getRemark(),
						resolveOperator(cmd.getOperatorEmpId()), LocalDateTime.now());
				return getBalance(memberId);
			}
			current = reload(current.getId());
		}
		throw new BizException(ErrorCode.COMMON_409, "储值账户并发更新，请重试");
	}

	private MemberBalance getOrCreateAccount(Long memberId) {
		MemberBalance account = findAccount(memberId);
		if (account != null) {
			return account;
		}
		MemberBalance created = new MemberBalance();
		created.setMemberId(memberId);
		created.setBalance(BigDecimal.ZERO);
		created.setTotalRecharge(BigDecimal.ZERO);
		created.setStatus(BALANCE_STATUS_ACTIVE);
		created.setVersion(0);
		try {
			balanceMapper.insert(created);
			return created;
		}
		catch (DuplicateKeyException ex) {
			MemberBalance existing = findAccount(memberId);
			if (existing != null) {
				return existing;
			}
			throw ex;
		}
	}

	private MemberBalance findAccount(Long memberId) {
		return balanceMapper.selectOne(Wrappers.<MemberBalance>lambdaQuery()
			.eq(MemberBalance::getMemberId, memberId)
			.last("LIMIT 1"));
	}

	private MemberBalance reload(Long id) {
		MemberBalance fresh = balanceMapper.selectById(id);
		if (fresh == null) {
			throw new BizException(CrmErrors.MBR_001, CrmErrors.MEMBER_NOT_FOUND);
		}
		return fresh;
	}

	private boolean existsRecord(Long memberId, int changeType, String refNo) {
		Long count = recordMapper.selectCount(Wrappers.<MemberBalanceRecord>lambdaQuery()
			.eq(MemberBalanceRecord::getMemberId, memberId)
			.eq(MemberBalanceRecord::getChangeType, changeType)
			.eq(MemberBalanceRecord::getRefNo, refNo));
		return count != null && count > 0;
	}

	private void insertRecord(Long memberId, int changeType, BigDecimal amount, BigDecimal before, BigDecimal after,
			String refNo, String remark, Long operatorEmpId, LocalDateTime now) {
		MemberBalanceRecord record = new MemberBalanceRecord();
		record.setMemberId(memberId);
		record.setChangeType(changeType);
		record.setAmount(amount);
		record.setBeforeBalance(before);
		record.setAfterBalance(after);
		record.setRefNo(refNo);
		record.setRemark(remark);
		record.setOperatorEmpId(operatorEmpId);
		record.setCreateTime(now);
		recordMapper.insert(record);
	}

	private Member requireMemberExists(Long memberId) {
		if (memberId == null) {
			throw new BizException(CrmErrors.MBR_001, CrmErrors.MEMBER_NOT_FOUND);
		}
		Member member = memberMapper.selectById(memberId);
		if (member == null) {
			throw new BizException(CrmErrors.MBR_001, CrmErrors.MEMBER_NOT_FOUND);
		}
		return member;
	}

	private void requireActiveMember(Long memberId) {
		Member member = requireMemberExists(memberId);
		if (member.getStatus() == null || member.getStatus() != CrmConstants.MEMBER_ACTIVE) {
			throw new BizException(CrmErrors.MBR_005, CrmErrors.MEMBER_INVALID);
		}
	}

	private BigDecimal requirePositive(BigDecimal amount, String name) {
		BigDecimal value = nvl(amount);
		if (value.signum() <= 0) {
			throw new BizException(ErrorCode.COMMON_400, name + "必须大于0");
		}
		return value;
	}

	private Long resolveOperator(Long cmdOperator) {
		return cmdOperator != null ? cmdOperator : OperatorContext.currentEmpId();
	}

	private BalanceRecordVO toVO(MemberBalanceRecord record) {
		BalanceRecordVO vo = new BalanceRecordVO();
		vo.setId(record.getId());
		vo.setMemberId(record.getMemberId());
		vo.setChangeType(record.getChangeType());
		vo.setAmount(record.getAmount());
		vo.setBeforeBalance(record.getBeforeBalance());
		vo.setAfterBalance(record.getAfterBalance());
		vo.setRefNo(record.getRefNo());
		vo.setRemark(record.getRemark());
		vo.setOperatorEmpId(record.getOperatorEmpId());
		vo.setCreateTime(record.getCreateTime());
		return vo;
	}

	private BigDecimal nvl(BigDecimal value) {
		return value == null ? BigDecimal.ZERO : value;
	}

}