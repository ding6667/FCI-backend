package com.fci.employee.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fci.employee.entity.RolePermission;
import org.apache.ibatis.annotations.Mapper;

/**
 * 角色-权限关联 Mapper，固定走 fci_employee 库。
 */
@Mapper
public interface RolePermissionMapper extends BaseMapper<RolePermission> {

}