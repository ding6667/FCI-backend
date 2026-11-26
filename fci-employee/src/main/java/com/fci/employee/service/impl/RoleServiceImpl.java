package com.fci.employee.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fci.employee.constant.EmployeeConstants;
import com.fci.common.exception.ErrorCode;
import com.fci.employee.dto.OperationLogCmd;
import com.fci.employee.dto.RoleSaveCmd;
import com.fci.employee.dto.RoleVO;
import com.fci.employee.entity.Permission;
import com.fci.employee.entity.Role;
import com.fci.employee.entity.RolePermission;
import com.fci.common.exception.BizException;
import com.fci.employee.mapper.PermissionMapper;
import com.fci.employee.mapper.RoleMapper;
import com.fci.employee.mapper.RolePermissionMapper;
import com.fci.employee.service.OperationLogService;
import com.fci.employee.service.PermissionCacheService;
import com.fci.employee.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 角色维护实现：内置角色禁删、授权全量替换并清理受影响员工权限缓存
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {

	private static final int BUILTIN_YES = 1;

	private static final String MODULE_SYS = "SYS";

	private static final String TARGET_ROLE = "ROLE";

	private static final Integer OPERATOR_TYPE_EMPLOYEE = 1;

	private final RoleMapper roleMapper;

	private final PermissionMapper permissionMapper;

	private final RolePermissionMapper rolePermissionMapper;

	private final PermissionCacheService permissionCacheService;

	private final OperationLogService operationLogService;

	@Override
	public Page<RoleVO> pageRoles(long current, long size, String roleName, String roleCode) {
		Page<Role> page = new Page<>(current <= 0 ? 1 : current, size <= 0 ? 10 : size);
		QueryWrapper<Role> wrapper = new QueryWrapper<>();
		if (StrUtil.isNotBlank(roleName)) {
			wrapper.like("role_name", roleName);
		}
		if (StrUtil.isNotBlank(roleCode)) {
			wrapper.like("role_code", roleCode);
		}
		wrapper.orderByAsc("id");

		Page<Role> result = roleMapper.selectPage(page, wrapper);
		Page<RoleVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
		voPage.setRecords(toRoleVOs(result.getRecords()));
		return voPage;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long saveRole(RoleSaveCmd cmd, Long operatorEmpId) {
		Role role = new Role();
		role.setRoleCode(cmd.getRoleCode());
		role.setRoleName(cmd.getRoleName());
		role.setDataScope(StrUtil.isBlank(cmd.getDataScope()) ? EmployeeConstants.SCOPE_STORE : cmd.getDataScope());
		role.setRemark(cmd.getRemark());
		role.setStatus(cmd.getStatus() == null ? EmployeeConstants.ROLE_ENABLED : cmd.getStatus());
		try {
			roleMapper.insert(role);
		}
		catch (DuplicateKeyException e) {
			throw new BizException(ErrorCode.EMP_004, "角色编码已存在");
		}
		recordAudit(operatorEmpId, "ROLE_SAVE", role.getId(), null, JSONUtil.toJsonStr(cmd));
		return role.getId();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void updateRole(Long roleId, RoleSaveCmd cmd, Long operatorEmpId) {
		Role existing = requireRole(roleId);
		String beforeJson = JSONUtil.toJsonStr(existing);

		Role patch = new Role();
		patch.setId(roleId);
		patch.setRoleCode(cmd.getRoleCode());
		patch.setRoleName(cmd.getRoleName());
		patch.setDataScope(cmd.getDataScope());
		patch.setRemark(cmd.getRemark());
		patch.setStatus(cmd.getStatus());
		try {
			roleMapper.updateById(patch);
		}
		catch (DuplicateKeyException e) {
			throw new BizException(ErrorCode.EMP_004, "角色编码已存在");
		}

		permissionCacheService.evictByRoleId(roleId);
		recordAudit(operatorEmpId, "ROLE_SAVE", roleId, beforeJson, JSONUtil.toJsonStr(roleMapper.selectById(roleId)));
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void deleteRole(Long roleId, Long operatorEmpId) {
		Role existing = requireRole(roleId);
		if (Integer.valueOf(BUILTIN_YES).equals(existing.getIsBuiltin())) {
			throw new BizException(ErrorCode.EMP_004, "内置角色禁止删除");
		}

		String beforeJson = JSONUtil.toJsonStr(existing);
		roleMapper.deleteById(roleId);
		permissionCacheService.evictByRoleId(roleId);
		recordAudit(operatorEmpId, "ROLE_SAVE", roleId, beforeJson, null);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void assignPermissions(Long roleId, List<Long> permIds, Long operatorEmpId) {
		requireRole(roleId);
		List<Long> targets = distinctIds(permIds);
		if (!targets.isEmpty()) {
			long exists = permissionMapper.selectCount(new QueryWrapper<Permission>().in("id", targets));
			if (exists != targets.size()) {
				throw new BizException(ErrorCode.EMP_004, "权限点不存在");
			}
		}

		List<Long> before = listRolePermIds(roleId);
		rolePermissionMapper.delete(new QueryWrapper<RolePermission>().eq("role_id", roleId));
		for (Long permId : targets) {
			RolePermission binding = new RolePermission();
			binding.setRoleId(roleId);
			binding.setPermId(permId);
			try {
				rolePermissionMapper.insert(binding);
			}
			catch (DuplicateKeyException ignored) {
				// UK(role_id, perm_id) 幂等：绑定已存在即视为成功
			}
		}

		permissionCacheService.evictByRoleId(roleId);
		recordAudit(operatorEmpId, "ROLE_PERM_ASSIGN", roleId, JSONUtil.toJsonStr(before),
				JSONUtil.toJsonStr(targets));
	}

	@Override
	public List<Long> listRolePermIds(Long roleId) {
		return rolePermissionMapper.selectList(new QueryWrapper<RolePermission>().eq("role_id", roleId))
			.stream()
			.map(RolePermission::getPermId)
			.filter(Objects::nonNull)
			.toList();
	}

	private Role requireRole(Long roleId) {
		Role role = roleId == null ? null : roleMapper.selectById(roleId);
		if (role == null) {
			throw new BizException(ErrorCode.EMP_004, "角色不存在");
		}
		return role;
	}

	private List<Long> distinctIds(List<Long> ids) {
		if (CollUtil.isEmpty(ids)) {
			return List.of();
		}
		return ids.stream().filter(Objects::nonNull).distinct().toList();
	}

	private List<RoleVO> toRoleVOs(List<Role> roles) {
		if (CollUtil.isEmpty(roles)) {
			return List.of();
		}
		List<Long> roleIds = roles.stream().map(Role::getId).toList();
		Map<Long, List<Long>> permIdsByRole = rolePermissionMapper
			.selectList(new QueryWrapper<RolePermission>().in("role_id", roleIds))
			.stream()
			.collect(Collectors.groupingBy(RolePermission::getRoleId,
					Collectors.mapping(RolePermission::getPermId, Collectors.toList())));

		List<RoleVO> result = new ArrayList<>(roles.size());
		for (Role role : roles) {
			RoleVO vo = new RoleVO();
			vo.setId(role.getId());
			vo.setRoleCode(role.getRoleCode());
			vo.setRoleName(role.getRoleName());
			vo.setDataScope(role.getDataScope());
			vo.setRemark(role.getRemark());
			vo.setStatus(role.getStatus());
			vo.setIsBuiltin(role.getIsBuiltin());
			vo.setPermIds(permIdsByRole.getOrDefault(role.getId(), List.of()));
			result.add(vo);
		}
		return result;
	}

	private void recordAudit(Long operatorEmpId, String action, Long targetId, String beforeJson, String afterJson) {
		OperationLogCmd cmd = new OperationLogCmd();
		cmd.setOperatorEmpId(operatorEmpId);
		cmd.setOperatorType(OPERATOR_TYPE_EMPLOYEE);
		cmd.setModule(MODULE_SYS);
		cmd.setAction(action);
		cmd.setTargetType(TARGET_ROLE);
		cmd.setTargetId(targetId);
		cmd.setBeforeJson(beforeJson);
		cmd.setAfterJson(afterJson);
		operationLogService.record(cmd);
	}

}