package com.fci.employee.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fci.employee.constant.EmployeeConstants;
import com.fci.common.exception.ErrorCode;
import com.fci.employee.dto.ApprovalQuery;
import com.fci.employee.dto.ApprovalResult;
import com.fci.employee.dto.ApprovalSubmitCmd;
import com.fci.employee.dto.ApprovalVO;
import com.fci.employee.dto.OperationLogCmd;
import com.fci.employee.entity.ApprovalRecord;
import com.fci.employee.entity.Employee;
import com.fci.employee.entity.EmployeeRole;
import com.fci.employee.entity.Role;
import com.fci.common.exception.BizException;
import com.fci.employee.mapper.ApprovalRecordMapper;
import com.fci.employee.mapper.EmployeeMapper;
import com.fci.employee.mapper.EmployeeRoleMapper;
import com.fci.employee.mapper.RoleMapper;
import com.fci.employee.service.ApprovalService;
import com.fci.employee.service.EmployeeService;
import com.fci.employee.service.OperationLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 审批服务实现，语义见 design.md §2.2 C-SVC-APR@1 与 §1.3.4。
 *
 * @author fci
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApprovalServiceImpl implements ApprovalService {

	private static final int APPROVE_PENDING = 0;

	private static final int LEVEL_WITHIN_QUOTA = 1;

	private static final int LEVEL_OVER_QUOTA = 2;

	private static final String REMARK_AUTO_PASS = "额度内自动通过";

	private static final String PERM_APPROVAL_DECIDE = "approval:decide";

	private static final String APPROVAL_NO_PREFIX = "AP";

	private static final String APPROVAL_SEQ_KEY_PREFIX = "fci:emp:approval:seq:";

	private static final Duration APPROVAL_SEQ_TTL = Duration.ofHours(48);

	private static final DateTimeFormatter APPROVAL_NO_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

	private static final String MODULE_SYS = "SYS";

	private static final String ACTION_APPROVAL_SUBMIT = "APPROVAL_SUBMIT";

	private static final String ACTION_APPROVAL_DECIDE = "APPROVAL_DECIDE";

	private static final String TARGET_TYPE_APPROVAL = "APPROVAL";

	private static final int OPERATOR_TYPE_EMPLOYEE = 1;

	private final ApprovalRecordMapper approvalRecordMapper;

	private final EmployeeMapper employeeMapper;

	private final EmployeeRoleMapper employeeRoleMapper;

	private final RoleMapper roleMapper;

	private final StringRedisTemplate stringRedisTemplate;

	private final EmployeeService employeeService;

	private final OperationLogService operationLogService;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public String submit(ApprovalSubmitCmd cmd) {
		ApprovalRecord pending = findPending(cmd.getBizType(), cmd.getBizId());
		if (pending != null) {
			return pending.getApprovalNo();
		}

		Employee applicant = employeeMapper.selectById(cmd.getApplyEmpId());
		if (applicant == null) {
			throw new BizException(ErrorCode.APR_001);
		}

		// 额度口径统一由 EmployeeService.withinLimit 判定（含在职校验）
		boolean autoPass = employeeService.withinLimit(cmd.getApplyEmpId(), cmd.getApplyAmount());
		int needLevel = autoPass ? LEVEL_WITHIN_QUOTA : LEVEL_OVER_QUOTA;
		Long approverEmpId = autoPass ? cmd.getApplyEmpId() : locateApprover(applicant, cmd.getApplyAmount());

		ApprovalRecord record = new ApprovalRecord();
		record.setApprovalNo(nextApprovalNo());
		record.setBizType(cmd.getBizType());
		record.setBizId(cmd.getBizId());
		record.setBizNo(cmd.getBizNo());
		record.setApplyEmpId(cmd.getApplyEmpId());
		record.setApplyAmount(cmd.getApplyAmount());
		record.setNeedLevel(needLevel);
		record.setApproverEmpId(approverEmpId);
		record.setSnapshotJson(cmd.getSnapshotJson());
		if (autoPass) {
			record.setApproveResult(ApprovalResult.PASS.getValue());
			record.setApproveTime(LocalDateTime.now());
			record.setApproveRemark(REMARK_AUTO_PASS);
		}
		else {
			record.setApproveResult(APPROVE_PENDING);
		}

		try {
			approvalRecordMapper.insert(record);
		}
		catch (DuplicateKeyException ex) {
			// 并发双写：以已存在的待审单兜底，不向调用方抛重复异常
			ApprovalRecord existing = findPending(cmd.getBizType(), cmd.getBizId());
			if (existing != null) {
				return existing.getApprovalNo();
			}
			throw ex;
		}

		logApproval(record, ACTION_APPROVAL_SUBMIT);
		return record.getApprovalNo();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void decide(String approvalNo, ApprovalResult result, String remark, Long approverEmpId) {
		if (result == null) {
			throw new IllegalArgumentException("裁决结果必填");
		}
		if (result == ApprovalResult.REJECT && !StringUtils.hasText(remark)) {
			throw new IllegalArgumentException("驳回时必须填写审批意见");
		}

		ApprovalRecord record = approvalRecordMapper
			.selectOne(Wrappers.<ApprovalRecord>lambdaQuery().eq(ApprovalRecord::getApprovalNo, approvalNo).last("LIMIT 1"));
		if (record == null) {
			throw new BizException(ErrorCode.APR_003);
		}
		if (!Objects.equals(record.getApproverEmpId(), approverEmpId)) {
			throw new BizException(ErrorCode.APR_002);
		}

		Employee approver = approverEmpId == null ? null : employeeMapper.selectById(approverEmpId);
		if (approver == null || !Integer.valueOf(EmployeeConstants.STATUS_ACTIVE).equals(approver.getStatus())) {
			throw new BizException(ErrorCode.APR_002);
		}
		BigDecimal limit = approver.getApprovalLimit() == null ? BigDecimal.ZERO : approver.getApprovalLimit();
		if (limit.compareTo(record.getApplyAmount()) < 0) {
			throw new BizException(ErrorCode.APR_002);
		}

		int rows = approvalRecordMapper.update(null,
				Wrappers.<ApprovalRecord>lambdaUpdate()
					.eq(ApprovalRecord::getApprovalNo, approvalNo)
					.eq(ApprovalRecord::getApproveResult, APPROVE_PENDING)
					.eq(ApprovalRecord::getApproverEmpId, approverEmpId)
					.set(ApprovalRecord::getApproveResult, result.getValue())
					.set(ApprovalRecord::getApproveTime, LocalDateTime.now())
					.set(ApprovalRecord::getApproveRemark, remark));
		if (rows == 0) {
			// 条件 UPDATE 未命中：单据已终态，幂等返回，不重复回调业务
			return;
		}

		record.setApproveResult(result.getValue());
		record.setApproveRemark(remark);
		record.setApproveTime(LocalDateTime.now());
		logApproval(record, ACTION_APPROVAL_DECIDE);
	}

	@Override
	public boolean checkApproved(String bizType, Long bizId) {
		Long approved = approvalRecordMapper.selectCount(Wrappers.<ApprovalRecord>lambdaQuery()
			.eq(ApprovalRecord::getBizType, bizType)
			.eq(ApprovalRecord::getBizId, bizId)
			.eq(ApprovalRecord::getApproveResult, ApprovalResult.PASS.getValue()));
		return approved != null && approved > 0;
	}

	@Override
	public Page<ApprovalVO> pageApprovals(ApprovalQuery query) {
		Page<ApprovalRecord> page = approvalRecordMapper.selectPage(query.toPage(),
				Wrappers.<ApprovalRecord>lambdaQuery()
					.eq(StringUtils.hasText(query.getBizType()), ApprovalRecord::getBizType, query.getBizType())
					.eq(query.getApproveResult() != null, ApprovalRecord::getApproveResult,
							query.getApproveResult())
					.eq(query.getApproverEmpId() != null, ApprovalRecord::getApproverEmpId,
							query.getApproverEmpId())
					.eq(query.getApplyEmpId() != null, ApprovalRecord::getApplyEmpId, query.getApplyEmpId())
					.like(StringUtils.hasText(query.getBizNo()), ApprovalRecord::getBizNo, query.getBizNo())
					.orderByDesc(ApprovalRecord::getId));

		Page<ApprovalVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
		List<ApprovalRecord> records = page.getRecords();
		if (records == null || records.isEmpty()) {
			result.setRecords(Collections.emptyList());
			return result;
		}

		Set<Long> empIds = records.stream()
			.flatMap(r -> java.util.stream.Stream.of(r.getApplyEmpId(), r.getApproverEmpId()))
			.filter(Objects::nonNull)
			.collect(Collectors.toSet());
		Map<Long, String> empNames = empIds.isEmpty() ? Collections.emptyMap()
				: employeeMapper.selectBatchIds(empIds)
					.stream()
					.collect(Collectors.toMap(Employee::getId, e -> e.getEmpName() == null ? "" : e.getEmpName(),
							(a, b) -> a));

		result.setRecords(records.stream().map(r -> toVO(r, empNames)).collect(Collectors.toList()));
		return result;
	}

	/**
	 * 定位超额单审批人：同门店在职且拥有裁决权限的员工中额度最低者，同店无人则取 ADMIN 角色在职员工。
	 */
	private Long locateApprover(Employee applicant, BigDecimal amount) {
		if (applicant.getStoreId() != null) {
			List<Employee> sameStore = employeeMapper.selectList(Wrappers.<Employee>lambdaQuery()
				.eq(Employee::getStatus, EmployeeConstants.STATUS_ACTIVE)
				.eq(Employee::getStoreId, applicant.getStoreId())
				.ge(Employee::getApprovalLimit, amount)
				.orderByAsc(Employee::getApprovalLimit)
				.orderByAsc(Employee::getId));
			for (Employee candidate : sameStore) {
				if (employeeService.hasPermission(candidate.getId(), PERM_APPROVAL_DECIDE)) {
					return candidate.getId();
				}
			}
		}

		Role adminRole = roleMapper
			.selectOne(Wrappers.<Role>lambdaQuery().eq(Role::getRoleCode, EmployeeConstants.ROLE_CODE_ADMIN).last("LIMIT 1"));
		if (adminRole != null) {
			List<Long> adminEmpIds = employeeRoleMapper
				.selectList(Wrappers.<EmployeeRole>lambdaQuery().eq(EmployeeRole::getRoleId, adminRole.getId()))
				.stream()
				.map(EmployeeRole::getEmployeeId)
				.filter(Objects::nonNull)
				.collect(Collectors.toList());
			if (!adminEmpIds.isEmpty()) {
				List<Employee> admins = employeeMapper.selectList(Wrappers.<Employee>lambdaQuery()
					.in(Employee::getId, adminEmpIds)
					.eq(Employee::getStatus, EmployeeConstants.STATUS_ACTIVE)
					.ge(Employee::getApprovalLimit, amount)
					.orderByAsc(Employee::getApprovalLimit)
					.orderByAsc(Employee::getId));
				if (!admins.isEmpty()) {
					return admins.get(0).getId();
				}
			}
		}

		throw new BizException(ErrorCode.APR_001);
	}

	private ApprovalRecord findPending(String bizType, Long bizId) {
		return approvalRecordMapper.selectOne(Wrappers.<ApprovalRecord>lambdaQuery()
			.eq(ApprovalRecord::getBizType, bizType)
			.eq(ApprovalRecord::getBizId, bizId)
			.eq(ApprovalRecord::getApproveResult, APPROVE_PENDING)
			.orderByDesc(ApprovalRecord::getId)
			.last("LIMIT 1"));
	}

	/**
	 * 单号规则：AP + yyyyMMdd + 6 位当日序列，序列取自 Redis 自增键（TTL 48h）。
	 */
	private String nextApprovalNo() {
		String date = LocalDate.now().format(APPROVAL_NO_DATE_FORMAT);
		String key = APPROVAL_SEQ_KEY_PREFIX + date;
		Long seq = stringRedisTemplate.opsForValue().increment(key);
		if (seq == null) {
			throw new BizException(ErrorCode.COMMON_500, "审批单号生成失败");
		}
		if (seq == 1L) {
			stringRedisTemplate.expire(key, APPROVAL_SEQ_TTL);
		}
		return APPROVAL_NO_PREFIX + date + String.format("%06d", seq);
	}

	private void logApproval(ApprovalRecord record, String action) {
		OperationLogCmd cmd = new OperationLogCmd();
		cmd.setOperatorEmpId(record.getApplyEmpId());
		cmd.setOperatorType(OPERATOR_TYPE_EMPLOYEE);
		cmd.setModule(MODULE_SYS);
		cmd.setAction(action);
		cmd.setTargetType(TARGET_TYPE_APPROVAL);
		cmd.setTargetId(record.getId());
		cmd.setAfterJson(buildApprovalJson(record));
		cmd.setClientIp(null);
		operationLogService.record(cmd);
	}

	private String buildApprovalJson(ApprovalRecord record) {
		return "{\"approvalNo\":\"" + record.getApprovalNo() + "\",\"bizType\":\"" + record.getBizType()
				+ "\",\"bizId\":" + record.getBizId() + ",\"applyEmpId\":" + record.getApplyEmpId()
				+ ",\"applyAmount\":" + record.getApplyAmount() + ",\"needLevel\":" + record.getNeedLevel()
				+ ",\"approverEmpId\":" + record.getApproverEmpId() + ",\"approveResult\":"
				+ record.getApproveResult() + ",\"approveRemark\":\"" + Objects.toString(record.getApproveRemark(), "")
				+ "\"}";
	}

	private ApprovalVO toVO(ApprovalRecord record, Map<Long, String> empNames) {
		ApprovalVO vo = new ApprovalVO();
		vo.setId(record.getId());
		vo.setApprovalNo(record.getApprovalNo());
		vo.setBizType(record.getBizType());
		vo.setBizId(record.getBizId());
		vo.setBizNo(record.getBizNo());
		vo.setApplyEmpId(record.getApplyEmpId());
		vo.setApplyEmpName(empNames.get(record.getApplyEmpId()));
		vo.setApplyAmount(record.getApplyAmount());
		vo.setNeedLevel(record.getNeedLevel());
		vo.setApproverEmpId(record.getApproverEmpId());
		vo.setApproverEmpName(empNames.get(record.getApproverEmpId()));
		vo.setApproveResult(record.getApproveResult());
		vo.setApproveTime(record.getApproveTime());
		vo.setApproveRemark(record.getApproveRemark());
		vo.setSnapshotJson(record.getSnapshotJson());
		vo.setCreateTime(record.getCreateTime());
		return vo;
	}

}