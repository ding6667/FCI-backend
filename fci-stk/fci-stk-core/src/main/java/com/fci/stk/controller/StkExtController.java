package com.fci.stk.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.stk.service.StockDisposalService;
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
 * 库存域扩展接口：盘点差异确认/调账（STK-D01）、报损转制果切（STK-D02）。
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "库存-盘点调账与转制")
public class StkExtController {

    private final JdbcTemplate jdbcTemplate;
    private final StockDisposalService stockDisposalService;

    @PostMapping("/stocktakes/{id}:confirm")
    @PreAuthorize("hasAuthority('stk:stocktake:manage')")
    @Operation(summary = "盘点复核确认（0草稿→1已确认）")
    public ApiResult<Void> confirmStocktake(@PathVariable Long id) {
        int n = jdbcTemplate.update("UPDATE stk_stocktake SET status=1,checker_emp_id=COALESCE(checker_emp_id,operator_emp_id),"
                + "end_time=?,update_time=? WHERE id=? AND status=0",
                LocalDateTime.now(), LocalDateTime.now(), id);
        if (n == 0) {
            throw new BizException(ErrorCode.COMMON_409, "盘点单不存在或状态不允许确认");
        }
        return ApiResult.ok();
    }

    @PostMapping("/stocktakes/{id}:adjust")
    @PreAuthorize("hasAuthority('stk:stocktake:manage')")
    @Operation(summary = "盘点差异调账（盘盈/盘亏入库存流水并调整可用量）")
    public ApiResult<Map<String, Object>> adjustStocktake(@PathVariable Long id) {
        Map<String, Object> st = jdbcTemplate.queryForMap("SELECT * FROM stk_stocktake WHERE id=?", id);
        if (((Number) st.get("status")).intValue() != 1) {
            throw new BizException(ErrorCode.COMMON_409, "请先确认盘点单");
        }
        String stocktakeNo = String.valueOf(st.get("stocktake_no"));
        Long storeId = ((Number) st.get("store_id")).longValue();
        List<Map<String, Object>> items = jdbcTemplate.queryForList(
                "SELECT * FROM stk_stocktake_item WHERE stocktake_id=?", id);
        int adjusted = 0;
        for (Map<String, Object> item : items) {
            BigDecimal diff = new BigDecimal(String.valueOf(item.get("diff_qty")));
            if (diff.signum() == 0) {
                continue;
            }
            Long skuId = ((Number) item.get("sku_id")).longValue();
            Long batchId = item.get("batch_id") == null ? null : ((Number) item.get("batch_id")).longValue();
            List<Map<String, Object>> inv = jdbcTemplate.queryForList(
                    "SELECT * FROM stk_inventory WHERE sku_id=? AND store_id=? AND is_deleted=0", skuId, storeId);
            BigDecimal before = BigDecimal.ZERO;
            if (inv.isEmpty()) {
                jdbcTemplate.update("INSERT INTO stk_inventory(sku_id,store_id,warehouse_qty,shelf_qty,frozen_qty,"
                                + "available_qty,in_transit_qty,safety_qty,warn_flag,version,create_time,update_time,is_deleted) "
                                + "VALUES(?,?,0,?,0,?,0,0,0,0,?,?,0)",
                        skuId, storeId, diff.max(BigDecimal.ZERO), diff.max(BigDecimal.ZERO),
                        LocalDateTime.now(), LocalDateTime.now());
            } else {
                Map<String, Object> row = inv.get(0);
                before = new BigDecimal(String.valueOf(row.get("shelf_qty")));
                BigDecimal after = before.add(diff);
                jdbcTemplate.update("UPDATE stk_inventory SET shelf_qty=?,available_qty=GREATEST(available_qty+?,0),"
                                + "version=version+1,update_time=? WHERE id=?",
                        after, diff, LocalDateTime.now(), ((Number) row.get("id")).longValue());
                before = new BigDecimal(String.valueOf(row.get("available_qty")));
            }
            BigDecimal afterQty = before.add(diff);
            if (batchId != null) {
                jdbcTemplate.update("UPDATE stk_batch SET available_qty=GREATEST(available_qty+?,0),update_time=? WHERE id=?",
                        diff, LocalDateTime.now(), batchId);
            }
            jdbcTemplate.update("INSERT INTO stk_inventory_log(sku_id,store_id,batch_id,change_type,before_qty,change_qty,"
                            + "after_qty,ref_type,ref_no,operator_emp_id,remark,create_time) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",
                    skuId, storeId, batchId, diff.signum() > 0 ? 9 : 10, before, diff, afterQty,
                    "STOCKTAKE", stocktakeNo, st.get("operator_emp_id"), "盘点差异调账", LocalDateTime.now());
            adjusted++;
        }
        jdbcTemplate.update("UPDATE stk_stocktake SET status=2,update_time=? WHERE id=?", LocalDateTime.now(), id);
        return ApiResult.ok(Map.of("stocktakeNo", stocktakeNo, "adjustedItems", adjusted));
    }

    @PostMapping("/waste-records:dispose")
    @PreAuthorize("hasAuthority('stk:waste:manage')")
    @Operation(summary = "临期/异常库存统一处置（折价/转制/停售/报损）")
    public ApiResult<Map<String, Object>> disposeWaste(@RequestBody Map<String, Object> body) {
        return ApiResult.ok(stockDisposalService.dispose(body));
    }

    @PostMapping("/waste-records:reprocess")
    @PreAuthorize("hasAuthority('stk:waste:manage')")
    @Operation(summary = "转制果切：按配方用量扣减批次可用量并记转制流水")
    public ApiResult<Map<String, Object>> reprocess(@RequestBody Map<String, Object> body) {
        Long recipeId = asLong(body.get("recipeId"));
        Long batchId = asLong(body.get("batchId"));
        BigDecimal portions = asDecimal(body.get("portions"));
        if (recipeId == null || batchId == null || portions.signum() <= 0) {
            throw new BizException(ErrorCode.COMMON_400, "recipeId/batchId/portions 必填且大于0");
        }
        Map<String, Object> batch = jdbcTemplate.queryForMap("SELECT * FROM stk_batch WHERE id=?", batchId);
        List<Map<String, Object>> recipeItems = jdbcTemplate.queryForList(
                "SELECT * FROM art_recipe_item WHERE recipe_id=?", recipeId);
        BigDecimal before = new BigDecimal(String.valueOf(batch.get("available_qty")));
        BigDecimal totalUsed = BigDecimal.ZERO;
        for (Map<String, Object> item : recipeItems) {
            totalUsed = totalUsed.add(new BigDecimal(String.valueOf(item.get("qty"))).multiply(portions));
        }
        if (totalUsed.signum() == 0) {
            totalUsed = portions;
        }
        BigDecimal after = before.subtract(totalUsed).max(BigDecimal.ZERO);
        jdbcTemplate.update("UPDATE stk_batch SET available_qty=?,update_time=? WHERE id=?", after, LocalDateTime.now(), batchId);
        Long skuId = ((Number) batch.get("sku_id")).longValue();
        Long storeId = ((Number) batch.get("store_id")).longValue();
        jdbcTemplate.update("INSERT INTO stk_inventory_log(sku_id,store_id,batch_id,change_type,before_qty,change_qty,"
                        + "after_qty,ref_type,ref_no,operator_emp_id,remark,create_time) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",
                skuId, storeId, batchId, 8, before, totalUsed.negate(), after, "REPROCESS",
                "RCP" + recipeId + "-" + System.currentTimeMillis(), asLong(body.get("operatorEmpId")),
                "转制果切扣料", LocalDateTime.now());
        return ApiResult.ok(Map.of("batchId", batchId, "recipeId", recipeId, "usedQty", totalUsed, "remainingQty", after));
    }

    private static Long asLong(Object o) {
        if (o == null) {
            return null;
        }
        return o instanceof Number n ? n.longValue() : Long.parseLong(String.valueOf(o));
    }

    private static BigDecimal asDecimal(Object o) {
        return o == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(o));
    }
}