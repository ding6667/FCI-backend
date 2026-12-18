package com.fci.employee.controller;

import com.fci.common.api.ApiResult;
import com.fci.employee.api.dto.EmployeeBrief;
import com.fci.employee.dto.vo.InnerUserVO;
import com.fci.employee.dto.vo.LoginResult;
import com.fci.employee.entity.Employee;
import com.fci.employee.repository.EmployeeRepository;
import com.fci.employee.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * 员工域内部接口，仅服务间调用（design.md §7 内部签名），供 auth 装载员工身份。
 *
 * <p>
 * 账号判定口径：工号 / 登录名 / 手机号命中 {@code employee_employee}；未命中返回 {@code data=null}，
 * 由 auth 统一返回 AUTH_001。口令校验在 auth 侧完成（§5）。
 * </p>
 */
@RestController
@RequestMapping("/inner/employee")
@RequiredArgsConstructor
@Tag(name = "内部接口")
public class InnerEmployeeController {

	private final EmployeeRepository employeeRepository;

	private final EmployeeService employeeService;

	/**
	 * 装载员工身份
	 * @param account 工号 / 登录名 / 手机号
	 * @return 员工身份与权限；未命中为 null
	 */
	@GetMapping("/load-user")
	@Operation(summary = "装载员工身份")
	public ApiResult<InnerUserVO> loadUser(
			@Parameter(description = "工号 / 登录名 / 手机号", example = "1001") @RequestParam(value = "account", required = false, defaultValue = "") String account) {
		Employee employee = findEmployee(account);
		if (employee == null) {
			return ApiResult.ok(null);
		}
		LoginResult login = employeeService.getLoginResult(employee.getId());
		InnerUserVO user = new InnerUserVO();
		user.setEmpId(employee.getId());
		user.setLoginName(employee.getLoginName());
		user.setEmpName(employee.getEmpName());
		user.setStoreId(employee.getStoreId());
		user.setPwdHash(employee.getPwdHash());
		user.setStatus(employee.getStatus());
		user.setRoles(login.getRoles());
		user.setPermissions(login.getPermissions());
		return ApiResult.ok(user);
	}

	/**
	 * 批量员工姓名查询，统一包装 ApiResult（design.md §2.2 C-INNER@1）。
	 * @param ids 员工 id 集合；空集合返回空 list，不存在的 id 忽略
	 */
	@GetMapping("/brief")
	@Operation(summary = "批量员工姓名查询")
	public ApiResult<List<EmployeeBrief>> briefs(
			@Parameter(description = "员工ID集合", example = "[1,2]") @RequestParam(value = "ids", required = false, defaultValue = "1,2") List<Long> ids) {
		if (ids == null || ids.isEmpty()) {
			return ApiResult.ok(List.of());
		}
		List<EmployeeBrief> briefs = employeeRepository.findAllById(ids).stream()
				.filter(Objects::nonNull)
				.map(e -> new EmployeeBrief(e.getId(), e.getEmpName()))
				.toList();
		return ApiResult.ok(briefs);
	}

	/**
	 * 查询员工可自批额度，供跨模块（如采购）判断是否需审批。
	 * @param empId 员工ID
	 * @param module 业务模块（预留，当前额度不区分模块）
	 * @return 可自批额度，员工不存在或未设置时返回 0
	 */
	@GetMapping("/{empId}/approval-limit")
	@Operation(summary = "查询员工可自批额度")
	public ApiResult<BigDecimal> approvalLimit(
			@Parameter(description = "员工ID", example = "1") @PathVariable Long empId,
			@Parameter(description = "业务模块（预留，当前额度不区分模块）", example = "PUR") @RequestParam(value = "module", required = false, defaultValue = "PUR") String module) {
		Employee employee = employeeRepository.findById(empId).orElse(null);
		BigDecimal limit = (employee == null || employee.getApprovalLimit() == null) ? BigDecimal.ZERO
				: employee.getApprovalLimit();
		return ApiResult.ok(limit);
	}

	private Employee findEmployee(String account) {
		if (!StringUtils.hasText(account)) {
			return null;
		}
		return employeeRepository.findFirstByLoginNameOrEmpNoOrPhone(account, account, account).orElse(null);
	}

}