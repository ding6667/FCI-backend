package com.fci.employee.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fci.employee.entity.EmployeeRole;
import org.apache.ibatis.annotations.Mapper;

/**
 * 员工-角色关联 Mapper，固定走 fci_employee 库。
 */
@Mapper
public interface EmployeeRoleMapper extends BaseMapper<EmployeeRole> {

}