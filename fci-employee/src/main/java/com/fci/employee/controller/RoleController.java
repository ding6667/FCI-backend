package com.fci.employee.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fci.common.api.ApiResult;
import com.fci.employee.security.OperatorContext;
import com.fci.employee.dto.RoleSaveCmd;
import com.fci.employee.dto.RoleVO;
import com.fci.employee.service.RoleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 角色与角色授权接口（design.md §2.2 C-REST@1 #13～#17）
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/roles")
@Tag(name = "角色管理")
public class RoleController {

	private final RoleService roleService;

	@GetMapping("/page")
	@PreAuthorize("hasAuthority('role:list')")
	@Operation(summary = "角色分页查询")
	public ApiResult<Page<RoleVO>> page(@RequestParam(defaultValue = "1") long current,
			@RequestParam(defaultValue = "10") long size, @RequestParam(required = false) String roleName,
			@RequestParam(required = false) String roleCode) {
		return ApiResult.ok(roleService.pageRoles(current, size, roleName, roleCode));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('role:add')")
	@Operation(summary = "新增角色")
	public ApiResult<Long> save(@Valid @RequestBody RoleSaveCmd cmd) {
		return ApiResult.ok(roleService.saveRole(cmd, operatorEmpId()));
	}

	@PutMapping("/{roleId}")
	@PreAuthorize("hasAuthority('role:edit')")
	@Operation(summary = "变更角色")
	public ApiResult<Void> update(@PathVariable Long roleId, @Valid @RequestBody RoleSaveCmd cmd) {
		roleService.updateRole(roleId, cmd, operatorEmpId());
		return ApiResult.ok();
	}

	@DeleteMapping("/{roleId}")
	@PreAuthorize("hasAuthority('role:del')")
	@Operation(summary = "删除角色")
	public ApiResult<Void> delete(@PathVariable Long roleId) {
		roleService.deleteRole(roleId, operatorEmpId());
		return ApiResult.ok();
	}

	@PutMapping("/{roleId}/permissions")
	@PreAuthorize("hasAuthority('role:grant')")
	@Operation(summary = "角色授权（全量替换）")
	public ApiResult<Void> assignPermissions(@PathVariable Long roleId, @RequestBody PermIdsCmd cmd) {
		roleService.assignPermissions(roleId, cmd.getPermIds(), operatorEmpId());
		return ApiResult.ok();
	}

	private Long operatorEmpId() {
		return OperatorContext.currentEmpId();
	}

	/**
	 * 角色授权入参
	 */
	@Data
	public static class PermIdsCmd {

		private List<Long> permIds;

	}

}