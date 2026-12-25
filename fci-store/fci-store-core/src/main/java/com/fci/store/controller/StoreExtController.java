package com.fci.store.controller;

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
 * 门店域扩展接口：离线收银补传（STORE-D02）、退换货代理（STORE-D03）、
 * 排班冲突校验（STORE-D04）、小票打印（STORE-D05）。
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "门店-离线/售后/排班扩展")
public class StoreExtController {

    private final JdbcTemplate jdbcTemplate;

    @PostMapping("/offline-trades")
    @PreAuthorize("hasAuthority('store:settlement')")
    @Operation(summary = "离线交易登记（断网期间本地收银，恢复后补传）")
    public ApiResult<Long> createOfflineTrade(@RequestBody Map<String, Object> body) {
        String tradeNo = str(body.get("tradeNo"));
        String idem = str(body.get("idempotencyKey"));
        if (tradeNo == null) {
            throw new BizException(ErrorCode.COMMON_400, "tradeNo 必填");
        }
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM store_offline_trade WHERE trade_no=? OR idempotency_key=?", Integer.class,
                tradeNo, idem);
        if (exists != null && exists > 0) {
            return ApiResult.ok(jdbcTemplate.queryForObject(
                    "SELECT id FROM store_offline_trade WHERE trade_no=? OR idempotency_key=?", Long.class, tradeNo, idem));
        }
        jdbcTemplate.update("INSERT INTO store_offline_trade(trade_no,store_id,employee_id,trade_time,amount,payment_method,"
                        + "payload_json,sync_status,idempotency_key,create_time,update_time) VALUES(?,?,?,?,?,?,?,0,?,?,?)",
                tradeNo, asLong(body.get("storeId")), asLong(body.get("employeeId")),
                str(body.get("tradeTime")) == null ? LocalDateTime.now() : str(body.get("tradeTime")),
                asDecimal(body.get("amount")), str(body.get("paymentMethod")), str(body.get("payloadJson")),
                idem, LocalDateTime.now(), LocalDateTime.now());
        return ApiResult.ok(jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class));
    }

    @PostMapping("/offline-trades:sync")
    @PreAuthorize("hasAuthority('store:settlement')")
    @Operation(summary = "离线交易批量补传（mock 同步成功）")
    public ApiResult<Map<String, Object>> syncOfflineTrades(@RequestBody(required = false) Map<String, Object> body) {
        List<Map<String, Object>> pending = jdbcTemplate.queryForList(
                "SELECT * FROM store_offline_trade WHERE sync_status IN (0,2) ORDER BY id LIMIT 100");
        for (Map<String, Object> row : pending) {
            jdbcTemplate.update("UPDATE store_offline_trade SET sync_status=1,update_time=? WHERE id=?",
                    LocalDateTime.now(), row.get("id"));
        }
        return ApiResult.ok(Map.of("synced", pending.size(), "mock", true));
    }

    @GetMapping("/offline-trades")
    @PreAuthorize("hasAuthority('store:settlement')")
    @Operation(summary = "离线交易列表")
    public ApiResult<List<Map<String, Object>>> offlineTrades(@RequestParam(required = false) Long storeId) {
        if (storeId == null) {
            return ApiResult.ok(jdbcTemplate.queryForList("SELECT * FROM store_offline_trade ORDER BY id DESC LIMIT 200"));
        }
        return ApiResult.ok(jdbcTemplate.queryForList(
                "SELECT * FROM store_offline_trade WHERE store_id=? ORDER BY id DESC LIMIT 200", storeId));
    }

    @PostMapping("/after-sales:proxy")
    @PreAuthorize("hasAuthority('store:settlement')")
    @Operation(summary = "店内退换货受理代理（同库写入 OMS 售后工单）")
    public ApiResult<String> proxyAfterSale(@RequestBody Map<String, Object> body) {
        String ticketNo = "AS" + System.currentTimeMillis();
        jdbcTemplate.update("INSERT INTO oms_after_sale_ticket(ticket_no,order_id,member_id,store_id,type,source_channel,"
                        + "apply_reason,final_amount,status,create_time,update_time,is_deleted) VALUES(?,?,?,?,?,?,?,?,?,?,?,0)",
                ticketNo, asLong(body.get("orderId")), asLong(body.get("memberId")), asLong(body.get("storeId")),
                asInt(body.get("type")) == 0 ? 1 : asInt(body.get("type")), 1, str(body.get("reason")),
                asDecimal(body.get("amount")), 0, LocalDateTime.now(), LocalDateTime.now());
        return ApiResult.ok(ticketNo);
    }

    @GetMapping("/shifts:schedule-check")
    @PreAuthorize("hasAuthority('store:shift')")
    @Operation(summary = "收银排班前校验员工人事排班冲突")
    public ApiResult<Boolean> scheduleCheck(@RequestParam Long employeeId, @RequestParam String workDate) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM employee_work_schedule WHERE employee_id=? AND work_date=? AND is_deleted=0",
                Integer.class, employeeId, workDate);
        return ApiResult.ok(count != null && count > 0);
    }

    @PostMapping("/receipts:print")
    @PreAuthorize("hasAuthority('store:settlement')")
    @Operation(summary = "小票打印（mock 返回小票内容，不接硬件）")
    public ApiResult<Map<String, Object>> printReceipt(@RequestBody Map<String, Object> body) {
        String tradeNo = str(body.get("tradeNo"));
        BigDecimal amount = asDecimal(body.get("amount"));
        String content = """
                ================ FCI 智慧零售 ================
                单号：%s
                金额：%s
                时间：%s
                收银员：%s
                ---------------------------------------------
                谢谢惠顾，欢迎再次光临
                ============================================
                """.formatted(tradeNo == null ? "MOCK" : tradeNo, amount.toPlainString(),
                LocalDateTime.now(), str(body.get("cashier")) == null ? "收银员" : str(body.get("cashier")));
        return ApiResult.ok(Map.of("tradeNo", tradeNo == null ? "" : tradeNo, "content", content, "mock", true));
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