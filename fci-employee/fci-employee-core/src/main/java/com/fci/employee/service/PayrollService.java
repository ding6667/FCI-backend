package com.fci.employee.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 员工工资核算 Service：工资单生成、提成计算、发放与工资流水。
 */
public interface PayrollService {

    Map<String, Object> createPayroll(Map<String, Object> body);

    List<Map<String, Object>> listPayroll(String period, Long employeeId);

    void payPayroll(Long id, Long operatorEmpId);

    BigDecimal calcCommission(BigDecimal salesAmount, BigDecimal commissionRate);
}