package com.fci.crm.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.crm.service.GroupBuyService;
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
 * 会员域扩展接口：社群团购与分佣（CRM-D01）、成长值流水与周期评级（CRM-D03）、
 * 触达预算审批（CRM-D05，写入员工审批表）。
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "会员-团购/成长值/预算扩展")
public class CrmExtController {

    private final JdbcTemplate jdbcTemplate;
    private final GroupBuyService groupBuyService;

    @GetMapping("/group-buys")
    @PreAuthorize("hasAuthority('marketing:view')")
    @Operation(summary = "团购活动列表")
    public ApiResult<List<Map<String, Object>>> groupBuys(@RequestParam(required = false) Long storeId,
                                                          @RequestParam(required = false) Integer status) {
        return ApiResult.ok(groupBuyService.list(storeId, status));
    }

    @PostMapping("/group-buys")
    @PreAuthorize("hasAuthority('marketing:manage')")
    @Operation(summary = "开团（团长发起，设置目标件数与团购价）")
    public ApiResult<Long> createGroupBuy(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(groupBuyService.create(body));
    }

    @PostMapping("/group-buys/{id}:join")
    @PreAuthorize("hasAuthority('member:manage')")
    @Operation(summary = "参团（累计件数，达到目标自动成团）")
    public ApiResult<Map<String, Object>> joinGroupBuy(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResult.ok(groupBuyService.join(id, body));
    }

    @PostMapping("/group-buys/{id}:complete")
    @PreAuthorize("hasAuthority('marketing:manage')")
    @Operation(summary = "强制成团并生成团长佣金（10%）")
    public ApiResult<Map<String, Object>> completeGroupBuy(@PathVariable Long id) {
        return ApiResult.ok(groupBuyService.complete(id));
    }

    @GetMapping("/group-buys/{id}/commissions")
    @PreAuthorize("hasAuthority('marketing:view')")
    @Operation(summary = "团购佣金明细")
    public ApiResult<List<Map<String, Object>>> commissions(@PathVariable Long id) {
        return ApiResult.ok(groupBuyService.commissions(id));
    }

    @GetMapping("/growth-records")
    @PreAuthorize("hasAuthority('member:view')")
    @Operation(summary = "成长值流水")
    public ApiResult<List<Map<String, Object>>> growthRecords(@RequestParam Long memberId) {
        return ApiResult.ok(jdbcTemplate.queryForList(
                "SELECT * FROM crm_growth_record WHERE member_id=? ORDER BY id DESC LIMIT 200", memberId));
    }

    @PostMapping("/growth-records")
    @PreAuthorize("hasAuthority('member:manage')")
    @Operation(summary = "手工调整成长值（写流水并更新会员成长值）")
    public ApiResult<Void> addGrowth(@RequestBody Map<String, Object> body) {
        Long memberId = asLong(body.get("memberId"));
        int change = asInt(body.get("changeValue"));
        Integer before = jdbcTemplate.queryForObject("SELECT growth_value FROM crm_member WHERE id=?", Integer.class, memberId);
        int b = before == null ? 0 : before;
        int after = Math.max(b + change, 0);
        jdbcTemplate.update("INSERT INTO crm_growth_record(member_id,change_value,before_value,after_value,reason,biz_no,create_time) "
                        + "VALUES(?,?,?,?,?,?,?)", memberId, change, b, after, str(body.get("reason")),
                str(body.get("bizNo")), LocalDateTime.now());
        jdbcTemplate.update("UPDATE crm_member SET growth_value=?,update_time=? WHERE id=?", after, LocalDateTime.now(), memberId);
        return ApiResult.ok();
    }

    @PostMapping("/members/{id}:relevel")
    @PreAuthorize("hasAuthority('member:manage')")
    @Operation(summary = "按成长值周期评级并更新会员等级")
    public ApiResult<Map<String, Object>> relevel(@PathVariable Long id) {
        Integer growth = jdbcTemplate.queryForObject("SELECT growth_value FROM crm_member WHERE id=?", Integer.class, id);
        int g = growth == null ? 0 : growth;
        List<Map<String, Object>> levels = jdbcTemplate.queryForList(
                "SELECT level_code,min_growth FROM crm_member_level_config WHERE status=1 ORDER BY min_growth DESC");
        String level = levels.isEmpty() ? "NORMAL" : String.valueOf(levels.get(0).get("level_code"));
        for (Map<String, Object> lv : levels) {
            if (g >= ((Number) lv.get("min_growth")).intValue()) {
                level = String.valueOf(lv.get("level_code"));
                break;
            }
        }
        jdbcTemplate.update("UPDATE crm_member SET level_code=?,update_time=? WHERE id=?", level, LocalDateTime.now(), id);
        return ApiResult.ok(Map.of("memberId", id, "growthValue", g, "levelCode", level));
    }

    @PostMapping("/outreach-tasks/{id}:budget-approval")
    @PreAuthorize("hasAuthority('marketing:manage')")
    @Operation(summary = "触达预算审批（写入员工审批表并返回审批单号）")
    public ApiResult<Map<String, Object>> budgetApproval(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        BigDecimal amount = body == null ? BigDecimal.ZERO : asDecimal(body.get("amount"));
        String approvalNo = "AP" + System.currentTimeMillis();
        jdbcTemplate.update("INSERT INTO employee_approval_record(approval_no,biz_type,biz_id,biz_no,apply_emp_id,"
                        + "apply_amount,need_level,approve_result,snapshot_json,create_time,update_time,is_deleted) "
                        + "VALUES(?,?,?,?,?,?,?,0,?,?,?,0)",
                approvalNo, "MKT_BUDGET", id, "OUTREACH-" + id, asLong(body == null ? null : body.get("applyEmpId")),
                amount, 2, "{\"outreachTaskId\":" + id + "}", LocalDateTime.now(), LocalDateTime.now());
        return ApiResult.ok(Map.of("approvalNo", approvalNo, "status", "PENDING", "mock", true));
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
        return o == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(o));
    }
}