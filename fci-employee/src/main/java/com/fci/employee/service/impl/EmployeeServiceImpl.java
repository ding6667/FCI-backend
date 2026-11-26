package com.fci.employee.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fci.employee.security.OperatorContext;
import com.fci.employee.constant.EmployeeCacheKey;
import com.fci.employee.constant.EmployeeConstants;
import com.fci.common.exception.ErrorCode;
import com.fci.employee.dto.EmployeeQuery;
import com.fci.employee.dto.EmployeeSaveCmd;
import com.fci.employee.dto.EmployeeVO;
import com.fci.employee.dto.LoginResult;
import com.fci.employee.dto.OperationLogCmd;
import com.fci.employee.dto.RoleVO;
import com.fci.employee.entity.ApprovalRecord;
import com.fci.employee.entity.Employee;
import com.fci.employee.entity.EmployeeRole;
import com.fci.employee.entity.Permission;
import com.fci.employee.entity.Role;
import com.fci.employee.entity.RolePermission;
import com.fci.employee.entity.Store;
import com.fci.common.exception.BizException;
import com.fci.employee.mapper.ApprovalRecordMapper;
import com.fci.employee.mapper.EmployeeMapper;
import com.fci.employee.mapper.EmployeeRoleMapper;
import com.fci.employee.mapper.PermissionMapper;
import com.fci.employee.mapper.RoleMapper;
import com.fci.employee.mapper.RolePermissionMapper;
import com.fci.employee.mapper.StoreMapper;
import com.fci.employee.service.DataScopeHelper;
import com.fci.employee.service.EmployeeService;
import com.fci.employee.service.OperationLogService;
import com.fci.employee.service.PermissionCacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 员工档案与账号全生命周期实现
 *
 * <p>
 * 登录失败计数与锁定键由 {@link EmployeeCacheKey} 统一生成；权限缓存失效委托
 * {@link PermissionCacheService}（C-PERM@1），数据范围由 {@link DataScopeHelper} 解析。
 * </p>
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class EmployeeServiceImpl implements EmployeeService {

	private static final String MODULE_SYS = "SYS";

	private static final String TARGET_EMPLOYEE = "EMPLOYEE";

	private static final Integer OPERATOR_TYPE_EMPLOYEE = 1;

	private static final Integer PENDING_APPROVAL = 0;

	private static final PasswordEncoder PASSWORD_ENCODER = PasswordEncoderFactories
		.createDelegatingPasswordEncoder();

	private final EmployeeMapper employeeMapper;

	private final RoleMapper roleMapper;

	private final PermissionMapper permissionMapper;

	private final EmployeeRoleMapper employeeRoleMapper;

	private final RolePermissionMapper rolePermissionMapper;

	private final ApprovalRecordMapper approvalRecordMapper;

	private final StoreMapper storeMapper;

	private final StringRedisTemplate stringRedisTemplate;

	private final PermissionCacheService permissionCacheService;

	private final DataScopeHelper dataScopeHelper;

	private final OperationLogService operationLogService;

	@Override
	public LoginResult login(String loginName, String pwd) {
		if (StrUtil.isBlank(loginName) || StrUtil.isBlank(pwd)) {
			throw new BizException(ErrorCode.AUTH_001);
		}
		String failKey = EmployeeCacheKey.loginFail(loginName);
		String lockKey = EmployeeCacheKey.loginLock(loginName);
		if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(lockKey))) {
			throw new BizException(ErrorCode.AUTH_003, EmployeeConstants.LOGIN_LOCKED_MESSAGE);
		}

		Employee employee = findEmployeeByAccount(loginName);
		if (employee == null || !PASSWORD_ENCODER.matches(pwd, employee.getPwdHash())) {
			// 账号不存在与口令错误统一提示，避免账号枚举
			recordLoginFail(failKey, lockKey);
			throw new BizException(ErrorCode.AUTH_001);
		}
		if (!Integer.valueOf(EmployeeConstants.STATUS_ACTIVE).equals(employee.getStatus())) {
			throw new BizException(ErrorCode.AUTH_003);
		}

		stringRedisTemplate.delete(List.of(failKey, lockKey));
		Employee lastLogin = new Employee();
		lastLogin.setId(employee.getId());
		lastLogin.setLastLoginTime(LocalDateTime.now());
		employeeMapper.updateById(lastLogin);
		return getLoginResult(employee.getId());
	}

	@Override
	public boolean hasPermission(Long empId, String permCode) {
		if (empId == null || StrUtil.isBlank(permCode)) {
			return false;
		}
		Employee employee = employeeMapper.selectById(empId);
		if (employee == null || !Integer.valueOf(EmployeeConstants.STATUS_ACTIVE).equals(employee.getStatus())) {
			return false;
		}
		List<Long> roleIds = loadActiveRoleIds(empId);
		if (roleIds.isEmpty()) {
			return false;
		}
		boolean admin = roleMapper.selectCount(new QueryWrapper<Role>().in("id", roleIds)
			.eq("role_code", EmployeeConstants.ROLE_CODE_ADMIN)) > 0;
		return admin || loadPermissionCodes(roleIds).contains(permCode);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void disableOnLeave(Long empId, LocalDate leaveDate) {
		Employee employee = requireEmployee(empId);
		if (Integer.valueOf(EmployeeConstants.STATUS_LEFT).equals(employee.getStatus())) {
			return;
		}
		long pending = approvalRecordMapper.selectCount(new QueryWrapper<ApprovalRecord>()
			.eq("apply_emp_id", empId)
			.eq("approve_result", PENDING_APPROVAL));
		if (pending > 0) {
			throw new BizException(ErrorCode.EMP_003);
		}

		String beforeJson = JSONUtil.toJsonStr(employee);
		Employee patch = new Employee();
		patch.setId(empId);
		patch.setStatus(EmployeeConstants.STATUS_LEFT);
		employeeMapper.updateById(patch);
		employeeRoleMapper.delete(new QueryWrapper<EmployeeRole>().eq("employee_id", empId));

		permissionCacheService.evict(empId);
		Map<String, Object> after = new LinkedHashMap<>();
		after.put("status", EmployeeConstants.STATUS_LEFT);
		after.put("leaveDate", leaveDate);
		recordAudit(currentEmpId(), "EMP_LEAVE", TARGET_EMPLOYEE, empId, beforeJson, JSONUtil.toJsonStr(after));
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void setApprovalLimit(Long empId, BigDecimal limit, Long operatorEmpId) {
		if (limit == null || limit.compareTo(BigDecimal.ZERO) < 0) {
			throw new IllegalArgumentException("额度不能为负数");
		}
		Employee employee = requireEmployee(empId);
		Employee operator = operatorEmpId == null ? null : employeeMapper.selectById(operatorEmpId);
		if (operator == null) {
			throw new BizException(ErrorCode.COMMON_404, "操作人不存在");
		}
		if (operator.getApprovalLimit() != null && limit.compareTo(operator.getApprovalLimit()) > 0) {
			throw new BizException(ErrorCode.EMP_002);
		}

		Employee patch = new Employee();
		patch.setId(empId);
		patch.setApprovalLimit(limit);
		employeeMapper.updateById(patch);

		Map<String, Object> before = new LinkedHashMap<>();
		before.put("approvalLimit", employee.getApprovalLimit());
		recordAudit(operatorEmpId, "QUOTA_CHANGE", TARGET_EMPLOYEE, empId, JSONUtil.toJsonStr(before),
				JSONUtil.toJsonStr(Map.of("approvalLimit", limit)));
	}

	@Override
	public Page<EmployeeVO> pageEmployees(EmployeeQuery query) {
		long current = query.getCurrent() <= 0 ? 1 : query.getCurrent();
		long size = query.getSize() <= 0 ? 10 : query.getSize();
		QueryWrapper<Employee> wrapper = new QueryWrapper<>();
		if (StrUtil.isNotBlank(query.getEmpNo())) {
			wrapper.like("emp_no", query.getEmpNo());
		}
		if (StrUtil.isNotBlank(query.getEmpName())) {
			wrapper.like("emp_name", query.getEmpName());
		}
		if (StrUtil.isNotBlank(query.getPhone())) {
			wrapper.like("phone", query.getPhone());
		}
		if (query.getStoreId() != null) {
			wrapper.eq("store_id", query.getStoreId());
		}
		if (query.getStatus() != null) {
			wrapper.eq("status", query.getStatus());
		}
		if (StrUtil.isNotBlank(query.getJobTitle())) {
			wrapper.like("job_title", query.getJobTitle());
		}
		applyDataScope(wrapper);
		wrapper.orderByDesc("id");

		Page<Employee> result = employeeMapper.selectPage(new Page<>(current, size), wrapper);
		Page<EmployeeVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
		voPage.setRecords(toEmployeeVOs(result.getRecords()));
		return voPage;
	}

	@Override
	public EmployeeVO getEmployee(Long empId) {
		return toEmployeeVOs(List.of(requireEmployee(empId))).get(0);
	}

	@Override
	public LoginResult getLoginResult(Long empId) {
		Employee employee = requireEmployee(empId);
		List<Role> roles = loadActiveRoles(empId);
		List<Long> roleIds = roles.stream().map(Role::getId).toList();

		LoginResult result = new LoginResult();
		result.setEmpId(employee.getId());
		result.setEmpNo(employee.getEmpNo());
		result.setEmpName(employee.getEmpName());
		result.setLoginName(employee.getLoginName());
		result.setStoreId(employee.getStoreId());
		result.setStoreName(loadStoreName(employee.getStoreId()));
		result.setJobTitle(employee.getJobTitle());
		result.setApprovalLimit(employee.getApprovalLimit());
		result.setRoles(roles.stream().map(Role::getRoleCode).toList());
		result.setPermissions(loadPermissionCodes(roleIds));
		return result;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long createEmployee(EmployeeSaveCmd cmd, Long operatorEmpId) {
		if (StrUtil.isBlank(cmd.getPassword())) {
			throw new BizException(ErrorCode.COMMON_400, "初始口令不能为空");
		}
		assertAccountUnique(cmd.getEmpNo(), cmd.getPhone(), cmd.getLoginName());

		Employee employee = new Employee();
		employee.setEmpNo(cmd.getEmpNo());
		employee.setEmpName(cmd.getEmpName());
		employee.setPhone(cmd.getPhone());
		employee.setStoreId(cmd.getStoreId());
		employee.setLoginName(cmd.getLoginName());
		employee.setPwdHash(PASSWORD_ENCODER.encode(cmd.getPassword()));
		employee.setJobTitle(cmd.getJobTitle());
		employee.setHealthCertNo(cmd.getHealthCertNo());
		employee.setHealthCertExpire(cmd.getHealthCertExpire());
		employee.setEntryDate(cmd.getEntryDate());
		employee.setStatus(EmployeeConstants.STATUS_ACTIVE);
		try {
			employeeMapper.insert(employee);
		}
		catch (DuplicateKeyException e) {
			throw new BizException(ErrorCode.EMP_001);
		}

		List<Long> roleIds = distinctIds(cmd.getRoleIds());
		if (!roleIds.isEmpty()) {
			assertRolesUsable(roleIds);
			insertRoleBindings(employee.getId(), roleIds, operatorEmpId);
		}
		recordAudit(operatorEmpId, "EMP_CREATE", TARGET_EMPLOYEE, employee.getId(), null,
				JSONUtil.toJsonStr(cmd));
		return employee.getId();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void updateEmployee(Long empId, EmployeeSaveCmd cmd, Long operatorEmpId) {
		Employee employee = requireEmployee(empId);
		String beforeJson = JSONUtil.toJsonStr(employee);

		Employee patch = new Employee();
		patch.setId(empId);
		patch.setEmpName(cmd.getEmpName());
		patch.setPhone(cmd.getPhone());
		patch.setStoreId(cmd.getStoreId());
		patch.setJobTitle(cmd.getJobTitle());
		patch.setHealthCertNo(cmd.getHealthCertNo());
		patch.setHealthCertExpire(cmd.getHealthCertExpire());
		patch.setEntryDate(cmd.getEntryDate());
		try {
			employeeMapper.updateById(patch);
		}
		catch (DuplicateKeyException e) {
			throw new BizException(ErrorCode.EMP_001);
		}
		recordAudit(operatorEmpId, "EMP_UPDATE", TARGET_EMPLOYEE, empId, beforeJson,
				JSONUtil.toJsonStr(employeeMapper.selectById(empId)));
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void resetPassword(Long empId, String newPassword, Long operatorEmpId) {
		if (StrUtil.isBlank(newPassword)) {
			throw new BizException(ErrorCode.COMMON_400, "新口令不能为空");
		}
		Employee employee = requireEmployee(empId);

		Employee patch = new Employee();
		patch.setId(empId);
		patch.setPwdHash(PASSWORD_ENCODER.encode(newPassword));
		employeeMapper.updateById(patch);

		stringRedisTemplate
			.delete(List.of(EmployeeCacheKey.loginFail(employee.getLoginName()),
					EmployeeCacheKey.loginLock(employee.getLoginName())));
		permissionCacheService.evict(empId);
		recordAudit(operatorEmpId, "PWD_RESET", TARGET_EMPLOYEE, empId, null, null);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void changeStatus(Long empId, Integer status, Long operatorEmpId) {
		if (status == null
				|| (status != EmployeeConstants.STATUS_ACTIVE && status != EmployeeConstants.STATUS_FROZEN)) {
			throw new IllegalArgumentException("仅允许在职（1）与冻结（2）之间切换");
		}
		Employee employee = requireEmployee(empId);
		if (Integer.valueOf(EmployeeConstants.STATUS_LEFT).equals(employee.getStatus())) {
			throw new BizException(ErrorCode.AUTH_003);
		}
		if (status.equals(employee.getStatus())) {
			return;
		}

		Employee patch = new Employee();
		patch.setId(empId);
		patch.setStatus(status);
		employeeMapper.updateById(patch);

		permissionCacheService.evict(empId);
		recordAudit(operatorEmpId, "EMP_STATUS", TARGET_EMPLOYEE, empId,
				JSONUtil.toJsonStr(Map.of("status", employee.getStatus())),
				JSONUtil.toJsonStr(Map.of("status", status)));
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void assignRoles(Long empId, List<Long> roleIds, Long operatorEmpId) {
		requireEmployee(empId);
		List<Long> targets = distinctIds(roleIds);
		if (!targets.isEmpty()) {
			assertRolesUsable(targets);
		}

		List<EmployeeRole> bindings = employeeRoleMapper
			.selectList(new QueryWrapper<EmployeeRole>().eq("employee_id", empId));
		List<Long> before = bindings.stream().map(EmployeeRole::getRoleId).toList();
		for (EmployeeRole binding : bindings) {
			if (!targets.contains(binding.getRoleId())) {
				employeeRoleMapper.deleteById(binding.getId());
			}
		}
		List<Long> added = targets.stream().filter(roleId -> !before.contains(roleId)).toList();
		insertRoleBindings(empId, added, operatorEmpId);

		permissionCacheService.evict(empId);
		recordAudit(operatorEmpId, "ROLE_ASSIGN", TARGET_EMPLOYEE, empId, JSONUtil.toJsonStr(before),
				JSONUtil.toJsonStr(targets));
	}

	@Override
	public boolean withinLimit(Long empId, BigDecimal amount) {
		if (empId == null || amount == null) {
			return false;
		}
		Employee employee = employeeMapper.selectById(empId);
		if (employee == null || !Integer.valueOf(EmployeeConstants.STATUS_ACTIVE).equals(employee.getStatus())) {
			return false;
		}
		return employee.getApprovalLimit() != null && amount.compareTo(employee.getApprovalLimit()) <= 0;
	}

	/**
	 * 按工号 / 登录名 / 手机号查找账号
	 */
	private Employee findEmployeeByAccount(String account) {
		return employeeMapper.selectOne(new QueryWrapper<Employee>()
			.and(wrapper -> wrapper.eq("login_name", account).or().eq("emp_no", account).or().eq("phone", account))
			.last("LIMIT 1"));
	}

	private void recordLoginFail(String failKey, String lockKey) {
		Long times = stringRedisTemplate.opsForValue().increment(failKey);
		if (times == null) {
			return;
		}
		if (times == 1L) {
			stringRedisTemplate.expire(failKey, Duration.ofSeconds(EmployeeConstants.LOGIN_FAIL_TTL_SECONDS));
		}
		if (times >= EmployeeConstants.MAX_LOGIN_FAIL_TIMES) {
			stringRedisTemplate.opsForValue()
				.set(lockKey, "1", Duration.ofSeconds(EmployeeConstants.LOGIN_LOCK_TTL_SECONDS));
			stringRedisTemplate.delete(failKey);
		}
	}

	private Employee requireEmployee(Long empId) {
		Employee employee = empId == null ? null : employeeMapper.selectById(empId);
		if (employee == null) {
			throw new BizException(ErrorCode.COMMON_404, "员工不存在");
		}
		return employee;
	}

	private void assertAccountUnique(String empNo, String phone, String loginName) {
		boolean duplicated = employeeMapper.selectCount(new QueryWrapper<Employee>().eq("emp_no", empNo)) > 0
				|| employeeMapper.selectCount(new QueryWrapper<Employee>().eq("phone", phone)) > 0
				|| employeeMapper.selectCount(new QueryWrapper<Employee>().eq("login_name", loginName)) > 0;
		if (duplicated) {
			throw new BizException(ErrorCode.EMP_001);
		}
	}

	private void assertRolesUsable(Collection<Long> roleIds) {
		long enabled = roleMapper.selectCount(
				new QueryWrapper<Role>().in("id", roleIds).eq("status", EmployeeConstants.ROLE_ENABLED));
		if (enabled != roleIds.size()) {
			throw new BizException(ErrorCode.EMP_004, "角色不存在或已停用");
		}
	}

	private void insertRoleBindings(Long empId, Collection<Long> roleIds, Long operatorEmpId) {
		for (Long roleId : roleIds) {
			EmployeeRole binding = new EmployeeRole();
			binding.setEmployeeId(empId);
			binding.setRoleId(roleId);
			binding.setGrantBy(operatorEmpId);
			binding.setGrantTime(LocalDateTime.now());
			try {
				employeeRoleMapper.insert(binding);
			}
			catch (DuplicateKeyException ignored) {
				// UK(employee_id, role_id) 幂等：绑定已存在即视为成功
			}
		}
	}

	private List<Long> distinctIds(List<Long> ids) {
		if (CollUtil.isEmpty(ids)) {
			return List.of();
		}
		return ids.stream().filter(Objects::nonNull).distinct().toList();
	}

	private List<Long> loadActiveRoleIds(Long empId) {
		return loadActiveRoles(empId).stream().map(Role::getId).toList();
	}

	private List<Role> loadActiveRoles(Long empId) {
		List<EmployeeRole> bindings = employeeRoleMapper
			.selectList(new QueryWrapper<EmployeeRole>().eq("employee_id", empId));
		List<Long> roleIds = bindings.stream()
			.map(EmployeeRole::getRoleId)
			.filter(Objects::nonNull)
			.distinct()
			.toList();
		if (roleIds.isEmpty()) {
			return List.of();
		}
		return roleMapper
			.selectList(new QueryWrapper<Role>().in("id", roleIds).eq("status", EmployeeConstants.ROLE_ENABLED));
	}

	private List<String> loadPermissionCodes(List<Long> roleIds) {
		if (CollUtil.isEmpty(roleIds)) {
			return List.of();
		}
		List<Long> permIds = rolePermissionMapper.selectList(new QueryWrapper<RolePermission>().in("role_id", roleIds))
			.stream()
			.map(RolePermission::getPermId)
			.filter(Objects::nonNull)
			.distinct()
			.toList();
		if (permIds.isEmpty()) {
			return List.of();
		}
		return permissionMapper.selectList(new QueryWrapper<Permission>().in("id", permIds))
			.stream()
			.map(Permission::getPermCode)
			.toList();
	}

	private String loadStoreName(Long storeId) {
		if (storeId == null) {
			return null;
		}
		Store store = storeMapper.selectById(storeId);
		return store == null ? null : store.getStoreName();
	}

	/**
	 * 数据范围（C-PERM@1）：由 DataScopeHelper 解析；无登录上下文（单元测试）不追加条件。
	 */
	private void applyDataScope(QueryWrapper<Employee> wrapper) {
		Long empId = currentEmpId();
		if (empId == null) {
			return;
		}
		DataScopeHelper.DataScope scope = dataScopeHelper.resolve(empId);
		if (scope.isAll()) {
			return;
		}
		if (scope.isStore() && scope.storeId() != null) {
			wrapper.eq("store_id", scope.storeId());
			return;
		}
		wrapper.eq("id", empId);
	}

	private List<EmployeeVO> toEmployeeVOs(List<Employee> employees) {
		if (CollUtil.isEmpty(employees)) {
			return List.of();
		}
		List<Long> empIds = employees.stream().map(Employee::getId).toList();
		List<Long> storeIds = employees.stream()
			.map(Employee::getStoreId)
			.filter(Objects::nonNull)
			.distinct()
			.toList();
		Map<Long, String> storeNames = storeIds.isEmpty() ? Map.of()
				: storeMapper.selectList(new QueryWrapper<Store>().in("id", storeIds))
					.stream()
					.collect(Collectors.toMap(Store::getId, store -> StrUtil.nullToEmpty(store.getStoreName())));

		List<EmployeeRole> bindings = employeeRoleMapper
			.selectList(new QueryWrapper<EmployeeRole>().in("employee_id", empIds));
		List<Long> roleIds = bindings.stream()
			.map(EmployeeRole::getRoleId)
			.filter(Objects::nonNull)
			.distinct()
			.toList();
		Map<Long, Role> roleMap = roleIds.isEmpty() ? Map.of()
				: roleMapper.selectList(new QueryWrapper<Role>().in("id", roleIds))
					.stream()
					.collect(Collectors.toMap(Role::getId, role -> role));
		Map<Long, List<RoleVO>> rolesByEmployee = bindings.stream()
			.collect(Collectors.groupingBy(EmployeeRole::getEmployeeId,
					Collectors.mapping(binding -> toBriefRoleVO(roleMap.get(binding.getRoleId())),
							Collectors.filtering(Objects::nonNull, Collectors.toList()))));

		List<EmployeeVO> result = new ArrayList<>(employees.size());
		for (Employee employee : employees) {
			EmployeeVO vo = new EmployeeVO();
			vo.setId(employee.getId());
			vo.setEmpNo(employee.getEmpNo());
			vo.setEmpName(employee.getEmpName());
			vo.setPhone(employee.getPhone());
			vo.setStoreId(employee.getStoreId());
			vo.setStoreName(storeNames.get(employee.getStoreId()));
			vo.setLoginName(employee.getLoginName());
			vo.setJobTitle(employee.getJobTitle());
			vo.setApprovalLimit(employee.getApprovalLimit());
			vo.setHealthCertNo(employee.getHealthCertNo());
			vo.setHealthCertExpire(employee.getHealthCertExpire());
			vo.setEntryDate(employee.getEntryDate());
			vo.setStatus(employee.getStatus());
			vo.setLastLoginTime(employee.getLastLoginTime());
			vo.setRoles(rolesByEmployee.getOrDefault(employee.getId(), List.of()));
			result.add(vo);
		}
		return result;
	}

	private RoleVO toBriefRoleVO(Role role) {
		if (role == null) {
			return null;
		}
		RoleVO vo = new RoleVO();
		vo.setId(role.getId());
		vo.setRoleCode(role.getRoleCode());
		vo.setRoleName(role.getRoleName());
		vo.setDataScope(role.getDataScope());
		vo.setStatus(role.getStatus());
		vo.setIsBuiltin(role.getIsBuiltin());
		return vo;
	}

	private Long currentEmpId() {
		return OperatorContext.currentEmpId();
	}

	private void recordAudit(Long operatorEmpId, String action, String targetType, Long targetId, String beforeJson,
			String afterJson) {
		OperationLogCmd cmd = new OperationLogCmd();
		cmd.setOperatorEmpId(operatorEmpId);
		cmd.setOperatorType(OPERATOR_TYPE_EMPLOYEE);
		cmd.setModule(MODULE_SYS);
		cmd.setAction(action);
		cmd.setTargetType(targetType);
		cmd.setTargetId(targetId);
		cmd.setBeforeJson(beforeJson);
		cmd.setAfterJson(afterJson);
		operationLogService.record(cmd);
	}

}