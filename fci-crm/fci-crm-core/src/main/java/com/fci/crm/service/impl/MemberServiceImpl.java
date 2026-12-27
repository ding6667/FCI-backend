package com.fci.crm.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.crm.constant.CrmConstants;
import com.fci.crm.constant.CrmErrors;
import com.fci.crm.dto.MemberDtos.MemberAssetVO;
import com.fci.crm.dto.MemberDtos.MemberLevelVO;
import com.fci.crm.dto.MemberDtos.MemberQuery;
import com.fci.crm.dto.MemberDtos.MemberRegisterCmd;
import com.fci.crm.dto.MemberDtos.MemberSnapshotVO;
import com.fci.crm.dto.MemberDtos.MemberUpdateCmd;
import com.fci.crm.dto.MemberDtos.MemberVO;
import com.fci.crm.dto.MemberDtos.PointsChangeCmd;
import com.fci.crm.dto.MemberDtos.PointsRecordVO;
import com.fci.crm.entity.Member;
import com.fci.crm.entity.MemberCoupon;
import com.fci.crm.entity.MemberLevelConfig;
import com.fci.crm.entity.PointsRecord;
import com.fci.crm.mapper.MemberCouponMapper;
import com.fci.crm.mapper.MemberLevelConfigMapper;
import com.fci.crm.mapper.MemberMapper;
import com.fci.crm.mapper.PointsRecordMapper;
import com.fci.crm.remote.RemoteOrderService;
import com.fci.crm.service.VerificationCodeService;
import com.fci.crm.security.OperatorContext;
import com.fci.crm.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 会员档案与积分实现。
 *
 * <p>积分流水是事实表，{@code crm_member.points_balance} 是缓存，更新走余额 CAS 防止并发丢单。</p>
 */
@Service
@RequiredArgsConstructor
public class MemberServiceImpl implements MemberService {

	private final MemberMapper memberMapper;

	private final PointsRecordMapper pointsRecordMapper;

	private final MemberLevelConfigMapper levelConfigMapper;

	private final MemberCouponMapper memberCouponMapper;

	private final RemoteOrderService remoteOrderService;

	private final VerificationCodeService verificationCodeService;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public MemberVO register(MemberRegisterCmd cmd) {
		if (cmd.getVerificationCode() == null || cmd.getVerificationCode().isBlank()
				|| !verificationCodeService.verify(cmd.getPhone(), cmd.getVerificationCode())) {
			throw new BizException(CrmErrors.MBR_004, "短信验证码无效或已过期");
		}
		Member existing = memberMapper.selectOne(Wrappers.<Member>lambdaQuery()
			.eq(Member::getPhone, cmd.getPhone())
			.last("LIMIT 1"));
		if (existing != null) {
			return toVO(existing, levelNameMap());
		}
		Member member = new Member();
		member.setMemberNo(nextMemberNo(cmd.getPhone()));
		member.setPhone(cmd.getPhone());
		member.setNickname(StringUtils.hasText(cmd.getNickname()) ? cmd.getNickname() : maskPhone(cmd.getPhone()));
		member.setRealName(cmd.getRealName());
		member.setGender(cmd.getGender() == null ? 0 : cmd.getGender());
		member.setBirthday(cmd.getBirthday());
		member.setLevelCode(CrmConstants.LEVEL_NORMAL);
		member.setPointsBalance(0);
		member.setPointsTotal(0);
		member.setGrowthValue(0);
		member.setRegisterChannel(StringUtils.hasText(cmd.getRegisterChannel()) ? cmd.getRegisterChannel() : "POS");
		member.setRegisterStoreId(cmd.getRegisterStoreId());
		member.setRegisterTime(LocalDateTime.now());
		member.setOrderCount(0);
		member.setTotalAmount(BigDecimal.ZERO);
		member.setCreditScore(CrmConstants.DEFAULT_CREDIT_SCORE);
		member.setAnonymizedFlag(0);
		member.setStatus(CrmConstants.MEMBER_ACTIVE);
		memberMapper.insert(member);
		return toVO(member, levelNameMap());
	}

	@Override
	public MemberVO getMember(Long memberId) {
		return toVO(requireMember(memberId), levelNameMap());
	}

	@Override
	public MemberVO getByPhone(String phone) {
		Member member = memberMapper.selectOne(Wrappers.<Member>lambdaQuery()
			.eq(Member::getPhone, phone)
			.last("LIMIT 1"));
		if (member == null) {
			throw new BizException(CrmErrors.MBR_001, CrmErrors.MEMBER_NOT_FOUND);
		}
		return toVO(member, levelNameMap());
	}

	@Override
	public PageResult<MemberVO> pageMembers(MemberQuery query) {
		Page<Member> page = memberMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()),
				Wrappers.<Member>lambdaQuery()
					.like(StringUtils.hasText(query.getPhone()), Member::getPhone, query.getPhone())
					.like(StringUtils.hasText(query.getMemberNo()), Member::getMemberNo, query.getMemberNo())
					.eq(StringUtils.hasText(query.getLevelCode()), Member::getLevelCode, query.getLevelCode())
					.eq(query.getStatus() != null, Member::getStatus, query.getStatus())
					.orderByDesc(Member::getId));
		Map<String, String> levelNames = levelNameMap();
		List<MemberVO> records = page.getRecords().stream().map(m -> toVO(m, levelNames)).toList();
		return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
	}

	@Override
	public MemberVO updateMember(Long memberId, MemberUpdateCmd cmd) {
		Member member = requireMember(memberId);
		if (member.getStatus() != CrmConstants.MEMBER_ACTIVE) {
			throw new BizException(CrmErrors.MBR_005, CrmErrors.MEMBER_INVALID);
		}
		Member update = new Member();
		update.setId(memberId);
		update.setNickname(cmd.getNickname());
		update.setRealName(cmd.getRealName());
		update.setGender(cmd.getGender());
		update.setBirthday(cmd.getBirthday());
		update.setRemark(cmd.getRemark());
		memberMapper.updateById(update);
		return getMember(memberId);
	}

	/**
	 * 注销前置校验：零积分、无未使用/使用中券；未完成订单校验 Todo 依赖订单域。
	 */
	@Override
	@Transactional(rollbackFor = Exception.class)
	public void cancelMember(Long memberId) {
		Member member = requireMember(memberId);
		if (member.getStatus() == CrmConstants.MEMBER_CANCELLED) {
			return;
		}
		if (member.getPointsBalance() != null && member.getPointsBalance() > 0) {
			throw new BizException(CrmErrors.MBR_004, CrmErrors.MEMBER_ASSET_NOT_CLEARED);
		}
		Long activeCoupons = memberCouponMapper.selectCount(Wrappers.<MemberCoupon>lambdaQuery()
			.eq(MemberCoupon::getMemberId, memberId)
			.in(MemberCoupon::getStatus, CrmConstants.COUPON_UNUSED, CrmConstants.COUPON_IN_USE));
		if (activeCoupons != null && activeCoupons > 0) {
			throw new BizException(CrmErrors.MBR_004, CrmErrors.MEMBER_ASSET_NOT_CLEARED);
		}
		Long unfinished = remoteOrderService.countUnfinishedOrders(memberId).getData();
		if (unfinished != null && unfinished > 0) {
			throw new BizException(CrmErrors.MBR_004, "存在未完成订单，不能注销");
		}
		memberMapper.update(null, Wrappers.<Member>lambdaUpdate()
			.eq(Member::getId, memberId)
			.set(Member::getStatus, CrmConstants.MEMBER_CANCELLED)
			.set(Member::getCancelTime, LocalDateTime.now())
			.set(Member::getAnonymizedFlag, 1)
			.set(Member::getPhone, "DEL" + memberId)
			.set(Member::getNickname, null)
			.set(Member::getRealName, null)
			.set(Member::getOpenId, null)
			.set(Member::getUnionId, null));
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public PointsRecordVO changePoints(Long memberId, PointsChangeCmd cmd) {
		Member member = requireMember(memberId);
		if (member.getStatus() != CrmConstants.MEMBER_ACTIVE) {
			throw new BizException(CrmErrors.MBR_005, CrmErrors.MEMBER_INVALID);
		}
		if (cmd.getPointsChange() == null || cmd.getPointsChange() == 0) {
			throw new BizException(CrmErrors.MBR_003, "变动积分不能为 0");
		}
		String source = StringUtils.hasText(cmd.getSource()) ? cmd.getSource() : "MANUAL";
		int changeType = cmd.getChangeType() == null ? CrmConstants.POINTS_MANUAL : cmd.getChangeType();
		String refNo = StringUtils.hasText(cmd.getRefNo()) ? cmd.getRefNo() : "MANUAL" + System.currentTimeMillis();
		PointsRecord duplicated = pointsRecordMapper.selectOne(Wrappers.<PointsRecord>lambdaQuery()
			.eq(PointsRecord::getMemberId, memberId)
			.eq(PointsRecord::getSource, source)
			.eq(PointsRecord::getChangeType, changeType)
			.eq(PointsRecord::getRefNo, refNo)
			.last("LIMIT 1"));
		if (duplicated != null) {
			return toVO(duplicated);
		}
		int before = member.getPointsBalance() == null ? 0 : member.getPointsBalance();
		int after = before + cmd.getPointsChange();
		if (after < 0) {
			throw new BizException(CrmErrors.MBR_003, CrmErrors.MEMBER_POINTS_NOT_ENOUGH);
		}

		PointsRecord record = new PointsRecord();
		record.setMemberId(memberId);
		record.setChangeType(changeType);
		record.setPointsChange(cmd.getPointsChange());
		record.setBeforeBalance(before);
		record.setAfterBalance(after);
		record.setSource(source);
		record.setRefNo(refNo);
		record.setAmountBase(cmd.getAmountBase());
		record.setExpireDate(cmd.getPointsChange() > 0 ? LocalDate.now().plusDays(CrmConstants.POINTS_VALID_DAYS) : null);
		record.setOperatorEmpId(OperatorContext.currentEmpId());
		record.setRemark(cmd.getRemark());
		pointsRecordMapper.insert(record);

		int growth = member.getGrowthValue() == null ? 0 : member.getGrowthValue();
		int total = member.getPointsTotal() == null ? 0 : member.getPointsTotal();
		if (changeType == CrmConstants.POINTS_EARN && cmd.getPointsChange() > 0) {
			growth += cmd.getPointsChange();
			total += cmd.getPointsChange();
		}
		String levelCode = resolveLevelCode(growth, member.getLevelCode());
		Member update = new Member();
		update.setId(memberId);
		update.setPointsBalance(after);
		update.setGrowthValue(growth);
		update.setPointsTotal(total);
		update.setLevelCode(levelCode);
		update.setLastOrderTime(source.equals("ORDER") ? LocalDateTime.now() : member.getLastOrderTime());
		int rows = memberMapper.update(update, Wrappers.<Member>lambdaUpdate()
			.eq(Member::getId, memberId)
			.eq(Member::getPointsBalance, before));
		if (rows == 0) {
			throw new BizException(CrmErrors.MBR_003, "积分余额并发变更，请重试");
		}
		return toVO(record);
	}

	@Override
	public PageResult<PointsRecordVO> pagePoints(Long memberId, long current, long size) {
		requireMember(memberId);
		Page<PointsRecord> page = pointsRecordMapper.selectPage(new Page<>(current, size),
				Wrappers.<PointsRecord>lambdaQuery()
					.eq(PointsRecord::getMemberId, memberId)
					.orderByDesc(PointsRecord::getId));
		List<PointsRecordVO> records = page.getRecords().stream().map(this::toVO).toList();
		return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
	}

	@Override
	public MemberSnapshotVO snapshot(Long memberId) {
		if (memberId == null || memberId == CrmConstants.GUEST_MEMBER_ID) {
			MemberSnapshotVO guest = new MemberSnapshotVO();
			guest.setId(CrmConstants.GUEST_MEMBER_ID);
			guest.setMemberNo("GUEST");
			guest.setLevelCode(CrmConstants.LEVEL_NORMAL);
			guest.setDiscountRate(BigDecimal.ONE);
			guest.setPointsRate(BigDecimal.ONE);
			guest.setPointsBalance(0);
			guest.setCreditScore(CrmConstants.DEFAULT_CREDIT_SCORE);
			guest.setStatus(CrmConstants.MEMBER_ACTIVE);
			return guest;
		}
		Member member = requireMember(memberId);
		MemberLevelConfig level = levelConfigMapper.selectOne(Wrappers.<MemberLevelConfig>lambdaQuery()
			.eq(MemberLevelConfig::getLevelCode, member.getLevelCode())
			.eq(MemberLevelConfig::getStatus, 1)
			.last("LIMIT 1"));
		MemberSnapshotVO vo = new MemberSnapshotVO();
		vo.setId(member.getId());
		vo.setMemberNo(member.getMemberNo());
		vo.setPhone(maskPhone(member.getPhone()));
		vo.setLevelCode(member.getLevelCode());
		vo.setDiscountRate(level == null ? BigDecimal.ONE : level.getDiscountRate());
		vo.setPointsRate(level == null ? BigDecimal.ONE : level.getPointsRate());
		vo.setPointsBalance(member.getPointsBalance());
		vo.setCreditScore(member.getCreditScore());
		vo.setStatus(member.getStatus());
		return vo;
	}

	@Override
	public MemberLevelVO getMemberLevel(Long memberId) {
		String levelCode = CrmConstants.LEVEL_NORMAL;
		if (memberId != null && memberId != CrmConstants.GUEST_MEMBER_ID) {
			Member member = memberMapper.selectById(memberId);
			if (member != null && StringUtils.hasText(member.getLevelCode())) {
				levelCode = member.getLevelCode();
			}
		}
		MemberLevelConfig level = levelConfigMapper.selectOne(Wrappers.<MemberLevelConfig>lambdaQuery()
			.eq(MemberLevelConfig::getLevelCode, levelCode)
			.eq(MemberLevelConfig::getStatus, 1)
			.last("LIMIT 1"));
		MemberLevelVO vo = new MemberLevelVO();
		if (level == null) {
			vo.setLevelCode(levelCode);
			vo.setLevelName(levelCode);
			vo.setDiscountRate(BigDecimal.ONE);
			vo.setPointsRate(BigDecimal.ONE);
			return vo;
		}
		vo.setLevelCode(level.getLevelCode());
		vo.setLevelName(level.getLevelName());
		vo.setDiscountRate(level.getDiscountRate());
		vo.setThresholdGrowth(level.getThresholdGrowth());
		vo.setPointsRate(level.getPointsRate());
		vo.setFreeFreightThreshold(level.getFreeFreightThreshold());
		vo.setStatus(level.getStatus());
		return vo;
	}

	@Override
	public MemberAssetVO getAsset(Long memberId) {
		Member member = requireMember(memberId);
		MemberLevelConfig level = levelConfigMapper.selectOne(Wrappers.<MemberLevelConfig>lambdaQuery()
			.eq(MemberLevelConfig::getLevelCode, member.getLevelCode())
			.eq(MemberLevelConfig::getStatus, 1)
			.last("LIMIT 1"));
		Long usableCoupons = memberCouponMapper.selectCount(Wrappers.<MemberCoupon>lambdaQuery()
			.eq(MemberCoupon::getMemberId, memberId)
			.eq(MemberCoupon::getStatus, CrmConstants.COUPON_UNUSED)
			.ge(MemberCoupon::getValidTo, LocalDateTime.now()));
		MemberAssetVO vo = new MemberAssetVO();
		vo.setMemberId(member.getId());
		vo.setLevelCode(member.getLevelCode());
		vo.setLevelName(level == null ? member.getLevelCode() : level.getLevelName());
		vo.setDiscountRate(level == null || level.getDiscountRate() == null ? BigDecimal.ONE : level.getDiscountRate());
		vo.setPointsRate(level == null || level.getPointsRate() == null ? BigDecimal.ONE : level.getPointsRate());
		vo.setPointsBalance(member.getPointsBalance() == null ? 0 : member.getPointsBalance());
		vo.setPointsExpiring(sumExpiringPoints(memberId));
		vo.setCreditScore(member.getCreditScore() == null ? CrmConstants.DEFAULT_CREDIT_SCORE : member.getCreditScore());
		vo.setUsableCouponCount(usableCoupons == null ? 0 : usableCoupons.intValue());
		vo.setMemberSince(member.getRegisterTime());
		return vo;
	}

	/**
	 * 临期积分：30 天内到期且尚未过期的获积流水之和，作为提醒口径。
	 */
	private int sumExpiringPoints(Long memberId) {
		LocalDate today = LocalDate.now();
		List<PointsRecord> records = pointsRecordMapper.selectList(Wrappers.<PointsRecord>lambdaQuery()
			.eq(PointsRecord::getMemberId, memberId)
			.eq(PointsRecord::getChangeType, CrmConstants.POINTS_EARN)
			.gt(PointsRecord::getPointsChange, 0)
			.ge(PointsRecord::getExpireDate, today)
			.le(PointsRecord::getExpireDate, today.plusDays(30)));
		return records.stream().mapToInt(r -> r.getPointsChange() == null ? 0 : r.getPointsChange()).sum();
	}

	@Override
	public List<MemberLevelVO> listLevels() {
		return levelConfigMapper.selectList(Wrappers.<MemberLevelConfig>lambdaQuery()
				.orderByAsc(MemberLevelConfig::getThresholdGrowth))
			.stream()
			.map(level -> {
				MemberLevelVO vo = new MemberLevelVO();
				vo.setLevelCode(level.getLevelCode());
				vo.setLevelName(level.getLevelName());
				vo.setDiscountRate(level.getDiscountRate());
				vo.setThresholdGrowth(level.getThresholdGrowth());
				vo.setPointsRate(level.getPointsRate());
				vo.setFreeFreightThreshold(level.getFreeFreightThreshold());
				vo.setStatus(level.getStatus());
				return vo;
			})
			.toList();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public com.fci.crm.dto.MallDtos.MemberBriefVO registerMall(MemberRegisterCmd cmd) {
		if (cmd.getPhone() == null || !cmd.getPhone().matches("^1[3-9]\\d{9}$")) {
			throw new BizException(com.fci.common.exception.ErrorCode.COMMON_400, "请输入正确的 11 位手机号");
		}
		Member existing = memberMapper.selectOne(Wrappers.<Member>lambdaQuery()
			.eq(Member::getPhone, cmd.getPhone())
			.last("LIMIT 1"));
		if (existing != null) {
			throw new BizException(CrmErrors.MBR_002, "该手机号已注册，请直接登录");
		}
		Member member = new Member();
		member.setMemberNo(nextMemberNo(cmd.getPhone()));
		member.setPhone(cmd.getPhone());
		member.setNickname(StringUtils.hasText(cmd.getNickname()) ? cmd.getNickname().trim() : maskPhone(cmd.getPhone()));
		member.setGender(0);
		member.setLevelCode(CrmConstants.LEVEL_NORMAL);
		member.setPointsBalance(0);
		member.setPointsTotal(0);
		member.setGrowthValue(0);
		member.setRegisterChannel(StringUtils.hasText(cmd.getRegisterChannel()) ? cmd.getRegisterChannel() : "MP");
		member.setRegisterStoreId(cmd.getRegisterStoreId());
		member.setRegisterTime(LocalDateTime.now());
		member.setOrderCount(0);
		member.setTotalAmount(BigDecimal.ZERO);
		member.setCreditScore(CrmConstants.DEFAULT_CREDIT_SCORE);
		member.setAnonymizedFlag(0);
		member.setStatus(CrmConstants.MEMBER_ACTIVE);
		memberMapper.insert(member);
		return toBrief(member);
	}

	@Override
	public com.fci.crm.dto.MallDtos.MemberBriefVO brief(Long memberId) {
		if (memberId == null) {
			return null;
		}
		Member member = memberMapper.selectById(memberId);
		return member == null ? null : toBrief(member);
	}

	@Override
	public com.fci.crm.dto.MallDtos.MemberBriefVO briefByPhone(String phone) {
		if (!StringUtils.hasText(phone)) {
			return null;
		}
		Member member = memberMapper.selectOne(Wrappers.<Member>lambdaQuery()
			.eq(Member::getPhone, phone.trim())
			.last("LIMIT 1"));
		return member == null ? null : toBrief(member);
	}

	@Override
	public com.fci.crm.dto.MallDtos.MemberBriefVO requireBriefByPhone(String phone) {
		com.fci.crm.dto.MallDtos.MemberBriefVO brief = briefByPhone(phone);
		if (brief == null) {
			throw new BizException(CrmErrors.MBR_001, CrmErrors.MEMBER_NOT_FOUND);
		}
		return brief;
	}

	private com.fci.crm.dto.MallDtos.MemberBriefVO toBrief(Member member) {
		MemberLevelConfig level = levelConfigMapper.selectOne(Wrappers.<MemberLevelConfig>lambdaQuery()
			.eq(MemberLevelConfig::getLevelCode, member.getLevelCode())
			.eq(MemberLevelConfig::getStatus, 1)
			.last("LIMIT 1"));
		com.fci.crm.dto.MallDtos.MemberBriefVO vo = new com.fci.crm.dto.MallDtos.MemberBriefVO();
		vo.setMemberId(member.getId());
		vo.setMemberNo(member.getMemberNo());
		vo.setNickname(member.getNickname());
		vo.setLevelCode(member.getLevelCode());
		vo.setLevelName(level == null ? member.getLevelCode() : level.getLevelName());
		vo.setDiscountRate(level == null || level.getDiscountRate() == null ? BigDecimal.ONE : level.getDiscountRate());
		vo.setPointsRate(level == null || level.getPointsRate() == null ? BigDecimal.ONE : level.getPointsRate());
		vo.setStatus(member.getStatus());
		return vo;
	}

	private Member requireMember(Long memberId) {
		if (memberId == null) {
			throw new BizException(CrmErrors.MBR_001, CrmErrors.MEMBER_NOT_FOUND);
		}
		Member member = memberMapper.selectById(memberId);
		if (member == null) {
			throw new BizException(CrmErrors.MBR_001, CrmErrors.MEMBER_NOT_FOUND);
		}
		return member;
	}

	/**
	 * 升级不降级：取门槛不高于当前成长值的最高等级。
	 */
	private String resolveLevelCode(int growth, String currentLevel) {
		List<MemberLevelConfig> levels = levelConfigMapper.selectList(Wrappers.<MemberLevelConfig>lambdaQuery()
			.eq(MemberLevelConfig::getStatus, 1)
			.orderByAsc(MemberLevelConfig::getThresholdGrowth));
		String matched = currentLevel;
		int matchedThreshold = -1;
		for (MemberLevelConfig level : levels) {
			int threshold = level.getThresholdGrowth() == null ? 0 : level.getThresholdGrowth();
			if (threshold <= growth && threshold >= matchedThreshold) {
				matchedThreshold = threshold;
				matched = level.getLevelCode();
			}
		}
		// 当前等级高于计算值时保持原级
		if (currentLevel != null && matched != null && !matched.equals(currentLevel)) {
			MemberLevelConfig current = levels.stream()
				.filter(l -> currentLevel.equals(l.getLevelCode()))
				.findFirst()
				.orElse(null);
			String matchedCode = matched;
			MemberLevelConfig candidate = levels.stream()
				.filter(l -> matchedCode.equals(l.getLevelCode()))
				.findFirst()
				.orElse(null);
			if (current != null && candidate != null) {
				int currentThreshold = current.getThresholdGrowth() == null ? 0 : current.getThresholdGrowth();
				int candidateThreshold = candidate.getThresholdGrowth() == null ? 0 : candidate.getThresholdGrowth();
				return candidateThreshold > currentThreshold ? matched : currentLevel;
			}
		}
		return matched == null ? CrmConstants.LEVEL_NORMAL : matched;
	}

	private Map<String, String> levelNameMap() {
		return levelConfigMapper.selectList(null)
			.stream()
			.collect(Collectors.toMap(MemberLevelConfig::getLevelCode,
					l -> l.getLevelName() == null ? l.getLevelCode() : l.getLevelName(), (a, b) -> a));
	}

	private String nextMemberNo(String phone) {
		String base = "M" + phone.substring(phone.length() - 8);
		Long exists = memberMapper.selectCount(Wrappers.<Member>lambdaQuery().eq(Member::getMemberNo, base));
		if (exists != null && exists > 0) {
			return base + (System.currentTimeMillis() % 100);
		}
		return base;
	}

	private String maskPhone(String phone) {
		if (phone == null || phone.length() < 7) {
			return phone;
		}
		return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
	}

	private MemberVO toVO(Member member, Map<String, String> levelNames) {
		MemberVO vo = new MemberVO();
		vo.setId(member.getId());
		vo.setMemberNo(member.getMemberNo());
		vo.setPhone(member.getPhone());
		vo.setNickname(member.getNickname());
		vo.setRealName(member.getRealName());
		vo.setGender(member.getGender());
		vo.setBirthday(member.getBirthday());
		vo.setLevelCode(member.getLevelCode());
		vo.setLevelName(levelNames.get(member.getLevelCode()));
		vo.setPointsBalance(member.getPointsBalance());
		vo.setPointsTotal(member.getPointsTotal());
		vo.setGrowthValue(member.getGrowthValue());
		vo.setRegisterChannel(member.getRegisterChannel());
		vo.setRegisterStoreId(member.getRegisterStoreId());
		vo.setRegisterTime(member.getRegisterTime());
		vo.setLastOrderTime(member.getLastOrderTime());
		vo.setOrderCount(member.getOrderCount());
		vo.setTotalAmount(member.getTotalAmount());
		vo.setUsableCouponCount(usableCouponCount(member.getId()));
		vo.setCreditScore(member.getCreditScore());
		vo.setStatus(member.getStatus());
		vo.setCancelTime(member.getCancelTime());
		vo.setRemark(member.getRemark());
		vo.setCreateTime(member.getCreateTime());
		return vo;
	}

	private int usableCouponCount(Long memberId) {
		if (memberId == null) {
			return 0;
		}
		Long count = memberCouponMapper.selectCount(Wrappers.<MemberCoupon>lambdaQuery()
			.eq(MemberCoupon::getMemberId, memberId)
			.eq(MemberCoupon::getStatus, CrmConstants.COUPON_UNUSED)
			.ge(MemberCoupon::getValidTo, LocalDateTime.now()));
		return count == null ? 0 : count.intValue();
	}

	private PointsRecordVO toVO(PointsRecord record) {
		PointsRecordVO vo = new PointsRecordVO();
		vo.setId(record.getId());
		vo.setMemberId(record.getMemberId());
		vo.setChangeType(record.getChangeType());
		vo.setPointsChange(record.getPointsChange());
		vo.setBeforeBalance(record.getBeforeBalance());
		vo.setAfterBalance(record.getAfterBalance());
		vo.setSource(record.getSource());
		vo.setRefNo(record.getRefNo());
		vo.setAmountBase(record.getAmountBase());
		vo.setExpireDate(record.getExpireDate());
		vo.setOperatorEmpId(record.getOperatorEmpId());
		vo.setRemark(record.getRemark());
		vo.setCreateTime(record.getCreateTime());
		return vo;
	}

}
