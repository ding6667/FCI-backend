package com.fci.employee.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 员工域扩展接口：薪酬工资单（SYS-D01）、排班冲突校验（SYS-D02/D04）。
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "员工-薪酬与排班扩展")
public class EmployeeExtController {

    private final JdbcTemplate jdbcTemplate;

    @PostMapping("/payrolls")
    @PreAuthorize("hasAuthority('employee:edit')")
    @Operation(summary = "生成工资单（简化算薪：基本工资+加班-扣款+提成）")
    public ApiResult<Long> createPayroll(@RequestBody Map<String, Object> body) {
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
        BigDecimal deduction = asDecimal(body.get("deductionAmount"));
        int attendanceDays = asInt(body.get("attendanceDays"));
        int overtimeMinutes = asInt(body.get("overtimeMinutes"));
        BigDecimal overtimePay = BigDecimal.valueOf(overtimeMinutes).multiply(new BigDecimal("0.5"));
        BigDecimal gross = base.add(commission).add(overtimePay);
        BigDecimal net = gross.subtract(deduction);
        String payrollNo = "PAY" + System.currentTimeMillis();
        jdbcTemplate.update("INSERT INTO employee_payroll(payroll_no,employee_id,store_id,period,base_salary,"
                        + "attendance_days,overtime_minutes,commission_amount,deduction_amount,gross_amount,net_amount,"
                        + "status,create_time,update_time,is_deleted) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,0)",
                payrollNo, employeeId, asLong(body.get("storeId")), period, base, attendanceDays, overtimeMinutes,
                commission, deduction, gross, net, 0, LocalDateTime.now(), LocalDateTime.now());
        Long id = jdbcTemplate.queryForObject("SELECT id FROM employee_payroll WHERE payroll_no=?", Long.class, payrollNo);
        return ApiResult.ok(id);
    }

    @GetMapping("/payrolls")
    @PreAuthorize("hasAuthority('employee:list')")
    @Operation(summary = "工资单查询")
    public ApiResult<List<Map<String, Object>>> payrolls(@RequestParam(required = false) String period,
                                                          @RequestParam(required = false) Long employeeId) {
        StringBuilder sql = new StringBuilder("SELECT * FROM employee_payroll WHERE is_deleted=0");
        java.util.List<Object> args = new java.util.ArrayList<>();
        if (period != null && !period.isBlank()) {
            sql.append(" AND period=?");
            args.add(period);
        }
        if (employeeId != null) {
            sql.append(" AND employee_id=?");
            args.add(employeeId);
        }
        sql.append(" ORDER BY id DESC");
        return ApiResult.ok(jdbcTemplate.queryForList(sql.toString(), args.toArray()));
    }

    @PostMapping("/payrolls/{id}:pay")
    @PreAuthorize("hasAuthority('employee:edit')")
    @Operation(summary = "工资单发放（置为已发放）")
    public ApiResult<Void> payPayroll(@PathVariable Long id) {
        int n = jdbcTemplate.update("UPDATE employee_payroll SET status=2,pay_time=?,update_time=? WHERE id=? AND status<>2",
                LocalDateTime.now(), LocalDateTime.now(), id);
        if (n == 0) {
            throw new BizException(ErrorCode.COMMON_409, "工资单不存在或已发放");
        }
        return ApiResult.ok();
    }

    @GetMapping("/inner/employee/schedules/check")
    @Operation(summary = "内部接口：员工指定日期是否已有排班（STORE 收银排班校验）")
    public ApiResult<Boolean> scheduleCheck(@RequestParam Long employeeId,
                                             @RequestParam String workDate,
                                             @RequestParam(required = false) Long storeId) {
        String sql = "SELECT COUNT(*) FROM employee_work_schedule WHERE employee_id=? AND work_date=? AND is_deleted=0";
        Integer count = storeId == null
                ? jdbcTemplate.queryForObject(sql, Integer.class, employeeId, workDate)
                : jdbcTemplate.queryForObject(sql + " AND store_id=?", Integer.class, employeeId, workDate, storeId);
        return ApiResult.ok(count != null && count > 0);
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private static Long asLong(Object o) {
        if (o == null) {
            return null;
        }
        return o instanceof Number n ? n.longValue() : Long.parseLong(String.valueOf(o));
    }

    private static int asInt(Object o) {
        if (o == null) {
            return 0;
        }
        return o instanceof Number n ? n.intValue() : Integer.parseInt(String.valueOf(o));
    }

    private static BigDecimal asDecimal(Object o) {
        if (o == null) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(String.valueOf(o));
    }
}