package com.fci.employee.service.impl;

import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.employee.service.PayrollService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 工资核算：基础工资 + 加班 + 提成 - 扣款，状态流转写工资流水。
 */
@Service
@RequiredArgsConstructor
public class PayrollServiceImpl implements PayrollService {

    private final JdbcTemplate jdbcTemplate;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> createPayroll(Map<String, Object> body) {
        Long employeeId = asLong(body.get("employeeId"));
        if (employeeId == null) {
            throw new BizException(ErrorCode.COMMON_400, "employeeId 必填");
        }
        String period = str(body.get("period"));
        if (period == null || period.isBlank()) {
            period = LocalDateTime.now().toLocalDate().toString().substring(0, 7);
        }
        BigDecimal base = asDecimal(body.get("baseSalary"));
        BigDecimal commission = asDecimal(body.get("commissionAmount"));
        BigDecimal salesAmount = asDecimal(body.get("salesAmount"));
        BigDecimal commissionRate = asDecimal(body.get("commissionRate"));
        if (commission.signum() == 0 && salesAmount.signum() > 0 && commissionRate.signum() > 0) {
            commission = calcCommission(salesAmount, commissionRate);
        }
        BigDecimal deduction = asDecimal(body.get("deductionAmount"));
        int attendanceDays = asInt(body.get("attendanceDays"));
        int overtimeMinutes = asInt(body.get("overtimeMinutes"));
        BigDecimal overtimePay = BigDecimal.valueOf(overtimeMinutes).multiply(new BigDecimal("0.5"));
        BigDecimal gross = base.add(commission).add(overtimePay).setScale(2, RoundingMode.HALF_UP);
        BigDecimal net = gross.subtract(deduction).setScale(2, RoundingMode.HALF_UP);
        String payrollNo = "PAY" + System.currentTimeMillis();
        jdbcTemplate.update("INSERT INTO employee_payroll(payroll_no,employee_id,store_id,period,base_salary,"
                        + "attendance_days,overtime_minutes,commission_amount,deduction_amount,gross_amount,net_amount,"
                        + "status,create_time,update_time,is_deleted) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,0)",
                payrollNo, employeeId, asLong(body.get("storeId")), period, base, attendanceDays, overtimeMinutes,
                commission, deduction, gross, net, 0, LocalDateTime.now(), LocalDateTime.now());
        Long id = jdbcTemplate.queryForObject("SELECT id FROM employee_payroll WHERE payroll_no=?", Long.class, payrollNo);
        recordStatus(id, "CREATE", 0, "生成工资单", asLong(body.get("operatorEmpId")));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", id);
        result.put("payrollNo", payrollNo);
        result.put("grossAmount", gross);
        result.put("netAmount", net);
        result.put("status", 0);
        return result;
    }

    @Override
    public List<Map<String, Object>> listPayroll(String period, Long employeeId) {
        StringBuilder sql = new StringBuilder("SELECT * FROM employee_payroll WHERE is_deleted=0");
        List<Object> args = new ArrayList<>();
        if (period != null && !period.isBlank()) {
            sql.append(" AND period=?");
            args.add(period);
        }
        if (employeeId != null) {
            sql.append(" AND employee_id=?");
            args.add(employeeId);
        }
        sql.append(" ORDER BY id DESC");
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void payPayroll(Long id, Long operatorEmpId) {
        int n = jdbcTemplate.update("UPDATE employee_payroll SET status=2,pay_time=?,update_time=? WHERE id=? AND status<>2",
                LocalDateTime.now(), LocalDateTime.now(), id);
        if (n == 0) {
            throw new BizException(ErrorCode.COMMON_409, "工资单不存在或已发放");
        }
        recordStatus(id, "PAY", 2, "工资发放", operatorEmpId);
    }

    @Override
    public BigDecimal calcCommission(BigDecimal salesAmount, BigDecimal commissionRate) {
        if (salesAmount == null || commissionRate == null) {
            return BigDecimal.ZERO;
        }
        return salesAmount.multiply(commissionRate).setScale(2, RoundingMode.HALF_UP);
    }

    private void recordStatus(Long payrollId, String action, int status, String remark, Long operatorEmpId) {
        jdbcTemplate.update("INSERT INTO employee_payroll_log(payroll_id,action,status,remark,operator_emp_id,create_time) "
                        + "VALUES(?,?,?,?,?,?)", payrollId, action, status, remark, operatorEmpId, LocalDateTime.now());
    }

    private static Long asLong(Object value) {
        return value == null ? null : value instanceof Number n ? n.longValue() : Long.parseLong(String.valueOf(value));
    }

    private static int asInt(Object value) {
        return value == null ? 0 : value instanceof Number n ? n.intValue() : Integer.parseInt(String.valueOf(value));
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static BigDecimal asDecimal(Object value) {
        return value == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(value));
    }
}