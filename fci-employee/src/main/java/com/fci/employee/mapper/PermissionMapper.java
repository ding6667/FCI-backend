package com.fci.employee.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fci.employee.entity.Permission;
import org.apache.ibatis.annotations.Mapper;

/**
 * 权限点 Mapper，固定走 fci_employee 库。
 */
@Mapper
public interface PermissionMapper extends BaseMapper<Permission> {

}