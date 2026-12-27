package com.fci.omp.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.omp.service.PlatformOrderService;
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
import java.util.Random;

/**
 * 线上商城扩展接口：购物车（OMP-D01）、渠道投放位（OMP-D02）、平台拉单 mock（OMP-D03）。
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "线上商城-购物车/投放/平台")
public class OmpExtController {

    private final JdbcTemplate jdbcTemplate;
    private final PlatformOrderService platformOrderService;

    @GetMapping("/cart")
    @Operation(summary = "查询购物车（按会员+门店）")
    public ApiResult<Map<String, Object>> cart(@RequestParam Long memberId, @RequestParam Long storeId) {
        List<Map<String, Object>> carts = jdbcTemplate.queryForList(
                "SELECT * FROM omp_cart WHERE member_id=? AND store_id=?", memberId, storeId);
        if (carts.isEmpty()) {
            return ApiResult.ok(Map.of("cartId", 0, "items", List.of()));
        }
        Long cartId = ((Number) carts.get(0).get("id")).longValue();
        List<Map<String, Object>> items = jdbcTemplate.queryForList(
                // BUG-1 修复：art_sku 无 sku_name 列，改取 sku_code 作为名称；顾客端请使用 /m/cart（MallCartService）
                "SELECT ci.*,s.sku_code AS sku_name,s.price FROM omp_cart_item ci LEFT JOIN art_sku s ON s.id=ci.sku_id WHERE ci.cart_id=?",
                cartId);
        return ApiResult.ok(Map.of("cartId", cartId, "items", items));
    }

    @PostMapping("/cart/items")
    @Operation(summary = "加入购物车（无购物车自动创建，同 SKU 累加）")
    public ApiResult<Long> addCartItem(@RequestBody Map<String, Object> body) {
        Long memberId = asLong(body.get("memberId"));
        Long storeId = asLong(body.get("storeId"));
        Long skuId = asLong(body.get("skuId"));
        BigDecimal qty = asDecimal(body.get("qty"));
        if (memberId == null || storeId == null || skuId == null || qty.signum() <= 0) {
            throw new BizException(ErrorCode.COMMON_400, "memberId/storeId/skuId/qty 必填");
        }
        List<Map<String, Object>> carts = jdbcTemplate.queryForList(
                "SELECT * FROM omp_cart WHERE member_id=? AND store_id=?", memberId, storeId);
        Long cartId;
        if (carts.isEmpty()) {
            jdbcTemplate.update("INSERT INTO omp_cart(member_id,store_id,create_time,update_time) VALUES(?,?,?,?)",
                    memberId, storeId, LocalDateTime.now(), LocalDateTime.now());
            cartId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        } else {
            cartId = ((Number) carts.get(0).get("id")).longValue();
        }
        List<Map<String, Object>> items = jdbcTemplate.queryForList(
                "SELECT * FROM omp_cart_item WHERE cart_id=? AND sku_id=?", cartId, skuId);
        if (items.isEmpty()) {
            jdbcTemplate.update("INSERT INTO omp_cart_item(cart_id,sku_id,qty,unit_price,create_time,update_time) "
                            + "VALUES(?,?,?,?,?,?)", cartId, skuId, qty, asDecimal(body.get("unitPrice")),
                    LocalDateTime.now(), LocalDateTime.now());
            return ApiResult.ok(jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class));
        }
        Long itemId = ((Number) items.get(0).get("id")).longValue();
        jdbcTemplate.update("UPDATE omp_cart_item SET qty=qty+?,update_time=? WHERE id=?", qty, LocalDateTime.now(), itemId);
        return ApiResult.ok(itemId);
    }

    @PutMapping("/cart/items/{id}")
    @Operation(summary = "修改购物车条目数量")
    public ApiResult<Void> updateCartItem(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        jdbcTemplate.update("UPDATE omp_cart_item SET qty=?,update_time=? WHERE id=?",
                asDecimal(body.get("qty")), LocalDateTime.now(), id);
        return ApiResult.ok();
    }

    @DeleteMapping("/cart/items/{id}")
    @Operation(summary = "移除购物车条目")
    public ApiResult<Void> deleteCartItem(@PathVariable Long id) {
        jdbcTemplate.update("DELETE FROM omp_cart_item WHERE id=?", id);
        return ApiResult.ok();
    }

    @GetMapping("/campaign-slots")
    @PreAuthorize("hasAuthority('omp:alloc')")
    @Operation(summary = "渠道投放位列表（首页/专题/活动）")
    public ApiResult<List<Map<String, Object>>> campaignSlots(@RequestParam(required = false) Long storeId,
                                                               @RequestParam(required = false) Integer slotType) {
        StringBuilder sql = new StringBuilder("SELECT * FROM omp_campaign_slot WHERE status=1");
        java.util.List<Object> args = new java.util.ArrayList<>();
        if (storeId != null) {
            sql.append(" AND (store_id=? OR store_id=0)");
            args.add(storeId);
        }
        if (slotType != null) {
            sql.append(" AND slot_type=?");
            args.add(slotType);
        }
        sql.append(" ORDER BY sort_order,id");
        return ApiResult.ok(jdbcTemplate.queryForList(sql.toString(), args.toArray()));
    }

    @PostMapping("/campaign-slots")
    @PreAuthorize("hasAuthority('omp:alloc')")
    @Operation(summary = "新增/修改投放位")
    public ApiResult<Long> saveCampaignSlot(@RequestBody Map<String, Object> body) {
        Long id = asLong(body.get("id"));
        if (id == null) {
            jdbcTemplate.update("INSERT INTO omp_campaign_slot(slot_code,slot_name,slot_type,store_id,channel_code,"
                            + "sku_id,start_time,end_time,sort_order,status,create_time,update_time) VALUES(?,?,?,?,?,?,?,?,?,1,?,?)",
                    str(body.get("slotCode")), str(body.get("slotName")), asInt(body.get("slotType")),
                    asLong(body.get("storeId")) == null ? 0L : asLong(body.get("storeId")), str(body.get("channelCode")),
                    asLong(body.get("skuId")), str(body.get("startTime")), str(body.get("endTime")),
                    asInt(body.get("sortOrder")), LocalDateTime.now(), LocalDateTime.now());
            return ApiResult.ok(jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class));
        }
        jdbcTemplate.update("UPDATE omp_campaign_slot SET slot_name=?,slot_type=?,store_id=?,channel_code=?,sku_id=?,"
                        + "start_time=?,end_time=?,sort_order=?,update_time=? WHERE id=?",
                str(body.get("slotName")), asInt(body.get("slotType")), asLong(body.get("storeId")) == null ? 0L : asLong(body.get("storeId")),
                str(body.get("channelCode")), asLong(body.get("skuId")), str(body.get("startTime")), str(body.get("endTime")),
                asInt(body.get("sortOrder")), LocalDateTime.now(), id);
        return ApiResult.ok(id);
    }

    @PostMapping("/platform-orders:mock-pull")
    @PreAuthorize("hasAuthority('omp:platform')")
    @Operation(summary = "第三方平台拉单（mock 随机订单）")
    public ApiResult<Map<String, Object>> mockPull(@RequestParam(required = false) Long platformId) {
        return ApiResult.ok(platformOrderService.pull(platformId));
    }

    @PostMapping("/platform-orders/{platformOrderNo}:accept")
    @PreAuthorize("hasAuthority('omp:platform')")
    @Operation(summary = "第三方平台订单接单确认")
    public ApiResult<Boolean> acceptPlatformOrder(@PathVariable String platformOrderNo) {
        return ApiResult.ok(platformOrderService.accept(platformOrderNo));
    }

    @PostMapping("/platform-orders/{platformOrderNo}:callback")
    @PreAuthorize("hasAuthority('omp:platform')")
    @Operation(summary = "第三方平台订单状态回传")
    public ApiResult<Boolean> callbackPlatformOrder(@PathVariable String platformOrderNo,
                                                    @RequestParam Integer status) {
        return ApiResult.ok(platformOrderService.callback(platformOrderNo, status));
    }

    @PostMapping("/platform-orders:retry-failed")
    @PreAuthorize("hasAuthority('omp:platform')")
    @Operation(summary = "第三方平台订单失败重试")
    public ApiResult<Integer> retryPlatformOrders() {
        return ApiResult.ok(platformOrderService.retryFailed());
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