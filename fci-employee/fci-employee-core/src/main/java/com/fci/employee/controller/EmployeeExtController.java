package com.fci.employee.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.employee.service.PayrollService;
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
    private final PayrollService payrollService;

    @PostMapping("/payrolls")
    @PreAuthorize("hasAuthority('employee:edit')")
    @Operation(summary = "生成工资单（基础工资+加班+提成-扣款，写工资流水）")
    public ApiResult<Long> createPayroll(@RequestBody Map<String, Object> body) {
        Map<String, Object> result = payrollService.createPayroll(body);
        return ApiResult.ok(((Number) result.get("id")).longValue());
    }

    @GetMapping("/payrolls")
    @PreAuthorize("hasAuthority('employee:list')")
    @Operation(summary = "工资单查询")
    public ApiResult<List<Map<String, Object>>> payrolls(@RequestParam(required = false) String period,
                                                          @RequestParam(required = false) Long employeeId) {
        return ApiResult.ok(payrollService.listPayroll(period, employeeId));
    }

    @PostMapping("/payrolls/{id}:pay")
    @PreAuthorize("hasAuthority('employee:edit')")
    @Operation(summary = "工资单发放（状态流转并记工资流水）")
    public ApiResult<Void> payPayroll(@PathVariable Long id) {
        payrollService.payPayroll(id, null);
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