package com.fci.stk.service.impl;

import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.employee.api.service.RemoteEmployeeService;
import com.fci.stk.service.StockDisposalService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 库存处置统一状态机：DISCOUNT 折价、REPROCESS 转制、STOP_SALE 停售、WASTE 报损。
 * 需要审批的处置校验员工域审批单，库存变化统一写 stk_inventory_log。
 */
@Service
@RequiredArgsConstructor
public class StockDisposalServiceImpl implements StockDisposalService {

    private final JdbcTemplate jdbcTemplate;
    private final RemoteEmployeeService remoteEmployeeService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> dispose(Map<String, Object> body) {
        String action = String.valueOf(body.getOrDefault("action", "")).toUpperCase();
        Long batchId = asLong(body.get("batchId"));
        if (batchId == null) {
            throw new BizException(ErrorCode.COMMON_400, "batchId 必填");
        }
        Long approvalId = asLong(body.get("approvalId"));
        if (approvalId != null) {
            Boolean approved = remoteEmployeeService.checkApproved(String.valueOf(approvalId)).getData();
            if (!Boolean.TRUE.equals(approved)) {
                throw new BizException("STK_005", "处置审批未通过");
            }
        }
        Map<String, Object> batch = jdbcTemplate.queryForMap("SELECT * FROM stk_batch WHERE id=?", batchId);
        BigDecimal before = asDecimal(batch.get("available_qty"));
        BigDecimal qty = asDecimal(body.get("qty"));
        int changeType;
        BigDecimal changeQty = BigDecimal.ZERO;
        String remark;
        switch (action) {
            case "STOP_SALE" -> {
                jdbcTemplate.update("UPDATE stk_batch SET status=3,update_time=? WHERE id=?", LocalDateTime.now(), batchId);
                changeType = 7;
                remark = "批次停售";
            }
            case "DISCOUNT" -> {
                changeType = 7;
                remark = "临期阶梯折价：" + body.getOrDefault("discountRate", "0");
            }
            case "REPROCESS" -> {
                BigDecimal portions = asDecimal(body.get("portions"));
                List<Map<String, Object>> recipeItems = jdbcTemplate.queryForList(
                        "SELECT qty FROM art_recipe_item WHERE recipe_id=?", asLong(body.get("recipeId")));
                BigDecimal used = BigDecimal.ZERO;
                for (Map<String, Object> item : recipeItems) {
                    used = used.add(asDecimal(item.get("qty")).multiply(portions));
                }
                if (used.signum() == 0) {
                    used = portions;
                }
                changeQty = used.negate();
                jdbcTemplate.update("UPDATE stk_batch SET available_qty=GREATEST(available_qty-?,0),update_time=? WHERE id=?",
                        used, LocalDateTime.now(), batchId);
                changeType = 8;
                remark = "转制果切扣料";
            }
            case "WASTE" -> {
                changeQty = qty.negate();
                jdbcTemplate.update("UPDATE stk_batch SET available_qty=GREATEST(available_qty-?,0),update_time=? WHERE id=?",
                        qty, LocalDateTime.now(), batchId);
                changeType = 6;
                remark = "报损登记";
            }
            default -> throw new BizException(ErrorCode.COMMON_400, "不支持的处置类型：" + action);
        }
        BigDecimal after = before.add(changeQty);
        jdbcTemplate.update("INSERT INTO stk_inventory_log(sku_id,store_id,batch_id,change_type,before_qty,change_qty,"
                        + "after_qty,ref_type,ref_no,operator_emp_id,remark,create_time) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",
                batch.get("sku_id"), batch.get("store_id"), batchId, changeType, before, changeQty, after,
                "DISPOSAL", String.valueOf(body.getOrDefault("refNo", "DSP" + System.currentTimeMillis())),
                asLong(body.get("operatorEmpId")), remark, LocalDateTime.now());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("batchId", batchId);
        result.put("action", action);
        result.put("beforeQty", before);
        result.put("changeQty", changeQty);
        result.put("afterQty", after);
        result.put("remark", remark);
        return result;
    }

    private static Long asLong(Object value) {
        return value == null ? null : value instanceof Number n ? n.longValue() : Long.parseLong(String.valueOf(value));
    }

    private static BigDecimal asDecimal(Object value) {
        return value == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(value));
    }
}
