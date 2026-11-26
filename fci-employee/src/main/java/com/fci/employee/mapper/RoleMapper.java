package com.fci.employee.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fci.employee.entity.Role;
import org.apache.ibatis.annotations.Mapper;

/**
 * 角色 Mapper，固定走 fci_employee 库。
 */
@Mapper
public interface RoleMapper extends BaseMapper<Role> {

}