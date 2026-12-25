package com.fci.oms.controller;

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
 * 订单域扩展接口：退货实物回收/复检（OMS-D01）、客诉责任判定（OMS-D02）、
 * 履约路由策略（OMS-D04）、评价聚合（OMS-D03）。
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "订单-退货/责任/路由扩展")
public class OmsExtController {

    private final JdbcTemplate jdbcTemplate;

    @GetMapping("/return-receipts")
    @PreAuthorize("hasAuthority('oms:after-sale:view')")
    @Operation(summary = "退货收货单列表")
    public ApiResult<List<Map<String, Object>>> returnReceipts(@RequestParam(required = false) String ticketNo) {
        if (ticketNo == null || ticketNo.isBlank()) {
            return ApiResult.ok(jdbcTemplate.queryForList(
                    "SELECT * FROM oms_return_receipt WHERE is_deleted=0 ORDER BY id DESC LIMIT 200"));
        }
        return ApiResult.ok(jdbcTemplate.queryForList(
                "SELECT * FROM oms_return_receipt WHERE ticket_no=? AND is_deleted=0", ticketNo));
    }

    @PostMapping("/return-receipts")
    @PreAuthorize("hasAuthority('oms:after-sale:manage')")
    @Operation(summary = "创建退货收货单（待复检）")
    public ApiResult<Long> createReturnReceipt(@RequestBody Map<String, Object> body) {
        String ticketNo = str(body.get("ticketNo"));
        if (ticketNo == null) {
            throw new BizException(ErrorCode.COMMON_400, "ticketNo 必填");
        }
        String receiptNo = "RR" + System.currentTimeMillis();
        jdbcTemplate.update("INSERT INTO oms_return_receipt(receipt_no,ticket_no,order_id,store_id,sku_id,batch_id,"
                        + "return_qty,inspect_result,stock_action,operator_emp_id,create_time,update_time,is_deleted) "
                        + "VALUES(?,?,?,?,?,?,?,0,0,?,?,?,0)",
                receiptNo, ticketNo, asLong(body.get("orderId")), asLong(body.get("storeId")),
                asLong(body.get("skuId")), asLong(body.get("batchId")), asDecimal(body.get("returnQty")),
                asLong(body.get("operatorEmpId")), LocalDateTime.now(), LocalDateTime.now());
        return ApiResult.ok(jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class));
    }

    @PostMapping("/return-receipts/{id}:inspect")
    @PreAuthorize("hasAuthority('oms:after-sale:manage')")
    @Operation(summary = "退货复检（合格回库 / 不合格报损）")
    public ApiResult<Map<String, Object>> inspectReturn(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        int inspectResult = asInt(body.get("inspectResult"));
        int stockAction = inspectResult == 1 ? 1 : 2;
        int n = jdbcTemplate.update("UPDATE oms_return_receipt SET inspect_result=?,inspect_remark=?,stock_action=?,"
                + "update_time=? WHERE id=? AND inspect_result=0", inspectResult, str(body.get("remark")),
                stockAction, LocalDateTime.now(), id);
        if (n == 0) {
            throw new BizException(ErrorCode.COMMON_409, "收货单不存在或已复检");
        }
        return ApiResult.ok(Map.of("id", id, "inspectResult", inspectResult, "stockAction", stockAction));
    }

    @PostMapping("/after-sales/{ticketNo}:liability")
    @PreAuthorize("hasAuthority('oms:after-sale:manage')")
    @Operation(summary = "客诉责任判定（供应商/仓库/配送/顾客）")
    public ApiResult<Void> decideLiability(@PathVariable String ticketNo, @RequestBody Map<String, Object> body) {
        String responsibility = str(body.get("responsibility"));
        if (responsibility == null) {
            throw new BizException(ErrorCode.COMMON_400, "responsibility 必填");
        }
        int n = jdbcTemplate.update("UPDATE oms_after_sale_ticket SET responsibility=?,handler_emp_id=?,update_time=? "
                + "WHERE ticket_no=?", responsibility, asLong(body.get("handlerEmpId")), LocalDateTime.now(), ticketNo);
        if (n == 0) {
            throw new BizException(ErrorCode.COMMON_404, "售后工单不存在");
        }
        return ApiResult.ok();
    }

    @GetMapping("/fulfillment-policies")
    @PreAuthorize("hasAuthority('oms:order:view')")
    @Operation(summary = "履约路由策略列表")
    public ApiResult<List<Map<String, Object>>> policies() {
        return ApiResult.ok(jdbcTemplate.queryForList(
                "SELECT * FROM oms_fulfillment_policy WHERE status=1 ORDER BY priority"));
    }

    @PostMapping("/fulfillment-policies")
    @PreAuthorize("hasAuthority('oms:order:manage')")
    @Operation(summary = "新增/修改履约路由策略")
    public ApiResult<Long> savePolicy(@RequestBody Map<String, Object> body) {
        Long id = asLong(body.get("id"));
        if (id == null) {
            jdbcTemplate.update("INSERT INTO oms_fulfillment_policy(policy_code,store_id,warehouse_id,priority,"
                            + "min_stock_rate,radius_km,status,create_time,update_time) VALUES(?,?,?,?,?,?,1,?,?)",
                    str(body.get("policyCode")), asLong(body.get("storeId")), asLong(body.get("warehouseId")),
                    asInt(body.get("priority")), asDecimal(body.get("minStockRate")), asDecimal(body.get("radiusKm")),
                    LocalDateTime.now(), LocalDateTime.now());
            return ApiResult.ok(jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class));
        }
        jdbcTemplate.update("UPDATE oms_fulfillment_policy SET store_id=?,warehouse_id=?,priority=?,min_stock_rate=?,"
                        + "radius_km=?,update_time=? WHERE id=?",
                asLong(body.get("storeId")), asLong(body.get("warehouseId")), asInt(body.get("priority")),
                asDecimal(body.get("minStockRate")), asDecimal(body.get("radiusKm")), LocalDateTime.now(), id);
        return ApiResult.ok(id);
    }

    @GetMapping("/orders/{orderNo}:route")
    @PreAuthorize("hasAuthority('oms:order:view')")
    @Operation(summary = "订单履约路由（按策略返回门店/仓，mock 兜底）")
    public ApiResult<Map<String, Object>> routeOrder(@PathVariable String orderNo) {
        List<Map<String, Object>> order = jdbcTemplate.queryForList(
                "SELECT id,store_id FROM oms_order WHERE order_no=?", orderNo);
        Long storeId = order.isEmpty() ? null : ((Number) order.get(0).get("store_id")).longValue();
        List<Map<String, Object>> policies = storeId == null ? List.of()
                : jdbcTemplate.queryForList("SELECT * FROM oms_fulfillment_policy WHERE store_id=? AND status=1 "
                        + "ORDER BY priority LIMIT 1", storeId);
        Object warehouseId = policies.isEmpty() ? 1 : policies.get(0).get("warehouse_id");
        return ApiResult.ok(Map.of("orderNo", orderNo, "storeId", storeId == null ? 0 : storeId,
                "warehouseId", warehouseId, "routeType", policies.isEmpty() ? "STORE_DIRECT" : "POLICY", "mock", policies.isEmpty()));
    }

    @GetMapping("/reviews/stats")
    @PreAuthorize("hasAuthority('oms:order:view')")
    @Operation(summary = "订单评价聚合（SKU/门店评分与差评数）")
    public ApiResult<List<Map<String, Object>>> reviewStats(@RequestParam(required = false) Long storeId) {
        String sql = "SELECT store_id,AVG(rating) avg_rating,COUNT(*) total,"
                + "SUM(CASE WHEN rating<=2 THEN 1 ELSE 0 END) bad_count "
                + "FROM omp_review WHERE is_deleted=0" + (storeId == null ? "" : " AND store_id=" + storeId)
                + " GROUP BY store_id";
        return ApiResult.ok(jdbcTemplate.queryForList(sql));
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