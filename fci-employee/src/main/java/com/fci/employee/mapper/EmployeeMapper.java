package com.fci.employee.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fci.employee.entity.Employee;
import org.apache.ibatis.annotations.Mapper;

/**
 * 员工与账号 Mapper，固定走 fci_employee 库。
 */
@Mapper
public interface EmployeeMapper extends BaseMapper<Employee> {

}