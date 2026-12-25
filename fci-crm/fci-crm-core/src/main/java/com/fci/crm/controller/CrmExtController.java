package com.fci.crm.controller;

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
 * 会员域扩展接口：社群团购与分佣（CRM-D01）、成长值流水与周期评级（CRM-D03）、
 * 触达预算审批（CRM-D05，写入员工审批表）。
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "会员-团购/成长值/预算扩展")
public class CrmExtController {

    private final JdbcTemplate jdbcTemplate;

    @GetMapping("/group-buys")
    @PreAuthorize("hasAuthority('marketing:view')")
    @Operation(summary = "团购活动列表")
    public ApiResult<List<Map<String, Object>>> groupBuys(@RequestParam(required = false) Long storeId,
                                                          @RequestParam(required = false) Integer status) {
        StringBuilder sql = new StringBuilder("SELECT * FROM crm_group_buy WHERE 1=1");
        java.util.List<Object> args = new java.util.ArrayList<>();
        if (storeId != null) {
            sql.append(" AND store_id=?");
            args.add(storeId);
        }
        if (status != null) {
            sql.append(" AND status=?");
            args.add(status);
        }
        sql.append(" ORDER BY id DESC LIMIT 200");
        return ApiResult.ok(jdbcTemplate.queryForList(sql.toString(), args.toArray()));
    }

    @PostMapping("/group-buys")
    @PreAuthorize("hasAuthority('marketing:manage')")
    @Operation(summary = "开团（团长发起，设置目标件数与团购价）")
    public ApiResult<Long> createGroupBuy(@RequestBody Map<String, Object> body) {
        String groupNo = "GB" + System.currentTimeMillis();
        jdbcTemplate.update("INSERT INTO crm_group_buy(group_no,sku_id,store_id,leader_member_id,target_qty,joined_qty,"
                        + "group_price,status,expire_time,create_time,update_time) VALUES(?,?,?,?,?,0,?,0,?,?,?)",
                groupNo, asLong(body.get("skuId")), asLong(body.get("storeId")), asLong(body.get("leaderMemberId")),
                asInt(body.get("targetQty")), asDecimal(body.get("groupPrice")), str(body.get("expireTime")),
                LocalDateTime.now(), LocalDateTime.now());
        return ApiResult.ok(jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class));
    }

    @PostMapping("/group-buys/{id}:join")
    @PreAuthorize("hasAuthority('member:manage')")
    @Operation(summary = "参团（累计件数，达到目标自动成团）")
    public ApiResult<Map<String, Object>> joinGroupBuy(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Map<String, Object> group = jdbcTemplate.queryForMap("SELECT * FROM crm_group_buy WHERE id=?", id);
        if (((Number) group.get("status")).intValue() != 0) {
            throw new BizException(ErrorCode.COMMON_409, "团购已结束");
        }
        Long memberId = asLong(body.get("memberId"));
        int qty = Math.max(asInt(body.get("qty")), 1);
        List<Map<String, Object>> exists = jdbcTemplate.queryForList(
                "SELECT * FROM crm_group_member WHERE group_id=? AND member_id=?", id, memberId);
        if (exists.isEmpty()) {
            jdbcTemplate.update("INSERT INTO crm_group_member(group_id,member_id,qty,pay_amount,join_time) VALUES(?,?,?,?,?)",
                    id, memberId, qty, asDecimal(body.get("payAmount")), LocalDateTime.now());
        } else {
            jdbcTemplate.update("UPDATE crm_group_member SET qty=qty+?,pay_amount=pay_amount+? WHERE group_id=? AND member_id=?",
                    qty, asDecimal(body.get("payAmount")), id, memberId);
        }
        jdbcTemplate.update("UPDATE crm_group_buy SET joined_qty=joined_qty+?,update_time=? WHERE id=?",
                qty, LocalDateTime.now(), id);
        Integer joined = jdbcTemplate.queryForObject("SELECT joined_qty FROM crm_group_buy WHERE id=?", Integer.class, id);
        Integer target = jdbcTemplate.queryForObject("SELECT target_qty FROM crm_group_buy WHERE id=?", Integer.class, id);
        boolean success = joined != null && target != null && joined >= target;
        if (success) {
            jdbcTemplate.update("UPDATE crm_group_buy SET status=1,update_time=? WHERE id=?", LocalDateTime.now(), id);
            generateCommission(id);
        }
        return ApiResult.ok(Map.of("groupId", id, "joinedQty", joined == null ? 0 : joined,
                "targetQty", target == null ? 0 : target, "success", success));
    }

    @PostMapping("/group-buys/{id}:complete")
    @PreAuthorize("hasAuthority('marketing:manage')")
    @Operation(summary = "强制成团并生成团长佣金（10%）")
    public ApiResult<Map<String, Object>> completeGroupBuy(@PathVariable Long id) {
        jdbcTemplate.update("UPDATE crm_group_buy SET status=1,update_time=? WHERE id=? AND status=0",
                LocalDateTime.now(), id);
        int count = generateCommission(id);
        return ApiResult.ok(Map.of("groupId", id, "commissionRows", count));
    }

    @GetMapping("/group-buys/{id}/commissions")
    @PreAuthorize("hasAuthority('marketing:view')")
    @Operation(summary = "团购佣金明细")
    public ApiResult<List<Map<String, Object>>> commissions(@PathVariable Long id) {
        return ApiResult.ok(jdbcTemplate.queryForList(
                "SELECT * FROM crm_commission WHERE group_id=? ORDER BY id", id));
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

    private int generateCommission(Long groupId) {
        Map<String, Object> group = jdbcTemplate.queryForMap("SELECT * FROM crm_group_buy WHERE id=?", groupId);
        Long leaderId = group.get("leader_member_id") == null ? null : ((Number) group.get("leader_member_id")).longValue();
        if (leaderId == null) {
            return 0;
        }
        BigDecimal total = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(pay_amount),0) FROM crm_group_member WHERE group_id=?", BigDecimal.class, groupId);
        BigDecimal commission = (total == null ? BigDecimal.ZERO : total).multiply(new BigDecimal("0.10"))
                .setScale(2, java.math.RoundingMode.HALF_UP);
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM crm_commission WHERE group_id=? AND member_id=?", Integer.class, groupId, leaderId);
        if (exists != null && exists > 0) {
            return 0;
        }
        jdbcTemplate.update("INSERT INTO crm_commission(group_id,member_id,commission_amount,status,create_time) "
                + "VALUES(?,?,?,0,?)", groupId, leaderId, commission, LocalDateTime.now());
        return 1;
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