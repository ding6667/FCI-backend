package com.fci.employee.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fci.employee.constant.EmployeeCacheKey;
import com.fci.employee.constant.EmployeeConstants;
import com.fci.employee.entity.EmployeeRole;
import com.fci.employee.entity.Permission;
import com.fci.employee.entity.Role;
import com.fci.employee.entity.RolePermission;
import com.fci.employee.mapper.EmployeeRoleMapper;
import com.fci.employee.mapper.PermissionMapper;
import com.fci.employee.mapper.RoleMapper;
import com.fci.employee.mapper.RolePermissionMapper;
import com.fci.employee.service.PermissionCacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 权限码缓存实现：`fci:emp:perms:{empId}` 集合，TTL 300s，未命中回源。
 * <p>
 * Redis 不可用时降级为直接查库，不影响鉴权判定，仅在主动失效时记录告警。
 *
 * @author employee-system
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionCacheServiceImpl implements PermissionCacheService {

	private static final Duration PERM_CACHE_TTL = Duration.ofSeconds(EmployeeConstants.PERM_CACHE_TTL_SECONDS);

	private final StringRedisTemplate redisTemplate;

	private final EmployeeRoleMapper employeeRoleMapper;

	private final RoleMapper roleMapper;

	private final RolePermissionMapper rolePermissionMapper;

	private final PermissionMapper permissionMapper;

	@Override
	public Set<String> getPermissions(Long empId) {
		if (empId == null) {
			return Collections.emptySet();
		}
		String key = EmployeeCacheKey.perms(empId);
		Set<String> cached = readCache(key);
		if (cached != null) {
			return cached;
		}
		Set<String> permissions = loadPermissions(empId);
		writeCache(key, permissions);
		return permissions;
	}

	@Override
	public void evict(Long empId) {
		if (empId == null) {
			return;
		}
		evictByEmpIds(List.of(empId));
	}

	@Override
	public void evictByEmpIds(Collection<Long> empIds) {
		if (empIds == null || empIds.isEmpty()) {
			return;
		}
		try {
			redisTemplate.delete(empIds.stream()
				.filter(Objects::nonNull)
				.map(EmployeeCacheKey::perms)
				.toList());
		}
		catch (RuntimeException ex) {
			log.warn("清理员工权限缓存失败 empIds={} ex={}", empIds, ex.getMessage());
		}
	}

	@Override
	public void evictByRoleId(Long roleId) {
		if (roleId == null) {
			return;
		}
		evictByRoleIds(List.of(roleId));
	}

	@Override
	public void evictByRoleIds(Collection<Long> roleIds) {
		if (roleIds == null || roleIds.isEmpty()) {
			return;
		}
		List<Long> empIds = employeeRoleMapper
			.selectList(Wrappers.<EmployeeRole>lambdaQuery()
				.in(EmployeeRole::getRoleId, roleIds)
				.eq(EmployeeRole::getIsDeleted, EmployeeConstants.NOT_DELETED))
			.stream()
			.map(EmployeeRole::getEmployeeId)
			.distinct()
			.toList();
		evictByEmpIds(empIds);
	}

	@Override
	public void evictAll() {
		try {
			Set<String> keys = redisTemplate.keys(EmployeeCacheKey.permsPattern());
			if (keys != null && !keys.isEmpty()) {
				redisTemplate.delete(keys);
			}
		}
		catch (RuntimeException ex) {
			log.warn("清空员工权限缓存失败 ex={}", ex.getMessage());
		}
	}

	/**
	 * 读取缓存，返回 null 表示未命中；空集合以占位值表示，避免反复回源
	 */
	private Set<String> readCache(String key) {
		try {
			if (!Boolean.TRUE.equals(redisTemplate.hasKey(key))) {
				return null;
			}
			Set<String> members = redisTemplate.opsForSet().members(key);
			if (members == null) {
				return Set.of();
			}
			return members.stream()
				.filter(StringUtils::hasText)
				.filter(code -> !EmployeeConstants.EMPTY_PERM_MARKER.equals(code))
				.collect(Collectors.toCollection(LinkedHashSet::new));
		}
		catch (RuntimeException ex) {
			log.warn("读取员工权限缓存失败 key={} ex={}", key, ex.getMessage());
			return null;
		}
	}

	private void writeCache(String key, Set<String> permissions) {
		try {
			String[] values = permissions.isEmpty() ? new String[] { EmployeeConstants.EMPTY_PERM_MARKER }
					: permissions.toArray(String[]::new);
			redisTemplate.opsForSet().add(key, values);
			redisTemplate.expire(key, PERM_CACHE_TTL);
		}
		catch (RuntimeException ex) {
			log.warn("写入员工权限缓存失败 key={} ex={}", key, ex.getMessage());
		}
	}

	/**
	 * 回源查询：t_employee_role ⋈ t_role ⋈ t_role_permission ⋈ t_permission，过滤软删除与停用角色
	 */
	private Set<String> loadPermissions(Long empId) {
		List<Long> roleIds = employeeRoleMapper
			.selectList(Wrappers.<EmployeeRole>lambdaQuery()
				.eq(EmployeeRole::getEmployeeId, empId)
				.eq(EmployeeRole::getIsDeleted, EmployeeConstants.NOT_DELETED))
			.stream()
			.map(EmployeeRole::getRoleId)
			.distinct()
			.toList();
		if (roleIds.isEmpty()) {
			return Collections.emptySet();
		}
		List<Long> enabledRoleIds = roleMapper
			.selectList(Wrappers.<Role>lambdaQuery()
				.in(Role::getId, roleIds)
				.eq(Role::getStatus, EmployeeConstants.ROLE_ENABLED)
				.eq(Role::getIsDeleted, EmployeeConstants.NOT_DELETED))
			.stream()
			.map(Role::getId)
			.toList();
		if (enabledRoleIds.isEmpty()) {
			return Collections.emptySet();
		}
		List<Long> permIds = rolePermissionMapper
			.selectList(Wrappers.<RolePermission>lambdaQuery()
				.in(RolePermission::getRoleId, enabledRoleIds)
				.eq(RolePermission::getIsDeleted, EmployeeConstants.NOT_DELETED))
			.stream()
			.map(RolePermission::getPermId)
			.distinct()
			.toList();
		if (permIds.isEmpty()) {
			return Collections.emptySet();
		}
		return permissionMapper
			.selectList(Wrappers.<Permission>lambdaQuery()
				.in(Permission::getId, permIds)
				.eq(Permission::getIsDeleted, EmployeeConstants.NOT_DELETED))
			.stream()
			.map(Permission::getPermCode)
			.filter(StringUtils::hasText)
			.collect(Collectors.toCollection(LinkedHashSet::new));
	}

}