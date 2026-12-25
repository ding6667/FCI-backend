package com.fci.pur.controller;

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
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 采购域扩展接口：供应商评分与限单（PUR-D01）、补货建议天气/活动因子 mock（PUR-D02）、
 * 到货预约窗口冲突校验（PUR-D03）。
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "采购-评分/补货/预约扩展")
public class PurExtController {

    private final JdbcTemplate jdbcTemplate;

    @GetMapping("/supplier-scores")
    @PreAuthorize("hasAuthority('pur:supplier:view')")
    @Operation(summary = "供应商周期评分查询")
    public ApiResult<List<Map<String, Object>>> scores(@RequestParam(required = false) Long supplierId,
                                                        @RequestParam(required = false) String period) {
        StringBuilder sql = new StringBuilder("SELECT * FROM pur_supplier_score WHERE 1=1");
        java.util.List<Object> args = new java.util.ArrayList<>();
        if (supplierId != null) {
            sql.append(" AND supplier_id=?");
            args.add(supplierId);
        }
        if (period != null && !period.isBlank()) {
            sql.append(" AND period=?");
            args.add(period);
        }
        sql.append(" ORDER BY period DESC,score DESC");
        return ApiResult.ok(jdbcTemplate.queryForList(sql.toString(), args.toArray()));
    }

    @PostMapping("/supplier-scores:refresh")
    @PreAuthorize("hasAuthority('pur:supplier:manage')")
    @Operation(summary = "按验收/退供数据重算供应商评分并生成限单建议")
    public ApiResult<Map<String, Object>> refreshScores(@RequestParam(required = false) String period) {
        String p = period == null || period.isBlank()
                ? LocalDate.now().toString().substring(0, 7) : period;
        List<Map<String, Object>> suppliers = jdbcTemplate.queryForList(
                "SELECT id,supplier_name FROM pur_supplier WHERE is_deleted=0");
        int updated = 0;
        for (Map<String, Object> s : suppliers) {
            Long supplierId = ((Number) s.get("id")).longValue();
            Integer receiptTotal = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM pur_goods_receipt WHERE supplier_id=? AND is_deleted=0", Integer.class, supplierId);
            Integer receiptPass = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM pur_goods_receipt WHERE supplier_id=? AND receipt_status=1 AND is_deleted=0",
                    Integer.class, supplierId);
            Integer claimCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM pur_return_claim WHERE supplier_id=? AND is_deleted=0", Integer.class, supplierId);
            BigDecimal passRate = receiptTotal == null || receiptTotal == 0 ? new BigDecimal("1.0000")
                    : BigDecimal.valueOf(receiptPass == null ? 0 : receiptPass)
                            .divide(BigDecimal.valueOf(receiptTotal), 4, RoundingMode.HALF_UP);
            int claim = claimCount == null ? 0 : claimCount;
            BigDecimal score = passRate.multiply(new BigDecimal("70"))
                    .add(new BigDecimal("30").subtract(BigDecimal.valueOf(Math.min(claim * 5L, 30L))))
                    .setScale(2, RoundingMode.HALF_UP);
            int orderLimit = score.compareTo(new BigDecimal("60")) < 0 ? 0 : score.compareTo(new BigDecimal("80")) < 0 ? 3 : 20;
            jdbcTemplate.update("INSERT INTO pur_supplier_score(supplier_id,period,receipt_pass_rate,on_time_rate,"
                            + "claim_count,claim_amount,score,grade,order_limit,create_time,update_time) "
                            + "VALUES(?,?,?,?,?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE receipt_pass_rate=VALUES(receipt_pass_rate),"
                            + "claim_count=VALUES(claim_count),score=VALUES(score),grade=VALUES(grade),"
                            + "order_limit=VALUES(order_limit),update_time=VALUES(update_time)",
                    supplierId, p, passRate, new BigDecimal("0.9500"), claim, BigDecimal.ZERO, score,
                    score.compareTo(new BigDecimal("90")) >= 0 ? "A" : score.compareTo(new BigDecimal("75")) >= 0 ? "B" : "C",
                    orderLimit, LocalDateTime.now(), LocalDateTime.now());
            updated++;
        }
        return ApiResult.ok(Map.of("period", p, "updated", updated));
    }

    @GetMapping("/replenish-suggestions/ext")
    @PreAuthorize("hasAuthority('pur:po:view')")
    @Operation(summary = "补货建议（含天气/活动因子 mock）")
    public ApiResult<List<Map<String, Object>>> replenishExt(@RequestParam(required = false) Long storeId) {
        double weatherFactor = 0.9 + new Random().nextDouble() * 0.3;
        double promoFactor = 0.95 + new Random().nextDouble() * 0.25;
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT i.sku_id,i.store_id,i.available_qty,i.safety_qty,COALESCE(s.sku_name,'') sku_name "
                        + "FROM stk_inventory i LEFT JOIN art_sku s ON s.id=i.sku_id "
                        + "WHERE i.is_deleted=0" + (storeId == null ? "" : " AND i.store_id=" + storeId)
                        + " ORDER BY i.available_qty ASC LIMIT 20");
        for (Map<String, Object> r : rows) {
            BigDecimal available = toDecimal(r.get("available_qty"));
            BigDecimal safety = toDecimal(r.get("safety_qty"));
            BigDecimal suggest = safety.add(safety.multiply(BigDecimal.valueOf(weatherFactor + promoFactor - 1.5)))
                    .subtract(available).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
            r.put("weatherFactor", BigDecimal.valueOf(weatherFactor).setScale(2, RoundingMode.HALF_UP));
            r.put("promoFactor", BigDecimal.valueOf(promoFactor).setScale(2, RoundingMode.HALF_UP));
            r.put("suggestQty", suggest);
        }
        return ApiResult.ok(rows);
    }

    @GetMapping("/delivery-appointments:window-check")
    @PreAuthorize("hasAuthority('pur:po:view')")
    @Operation(summary = "到货预约窗口容量校验（同门店同日同窗口最多 3 单）")
    public ApiResult<Map<String, Object>> windowCheck(@RequestParam Long storeId,
                                                       @RequestParam String arriveDate,
                                                       @RequestParam String timeWindow) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pur_delivery_appointment WHERE store_id=? AND arrive_date=? AND time_window=? "
                        + "AND status<>2 AND is_deleted=0", Integer.class, storeId, arriveDate, timeWindow);
        int used = count == null ? 0 : count;
        boolean available = used < 3;
        return ApiResult.ok(Map.of("storeId", storeId, "arriveDate", arriveDate, "timeWindow", timeWindow,
                "used", used, "capacity", 3, "available", available));
    }

    private static BigDecimal toDecimal(Object o) {
        return o == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(o));
    }
}