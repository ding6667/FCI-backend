package com.fci.store.service.impl;

import com.fci.common.exception.BizException;
import com.fci.employee.api.service.RemoteEmployeeService;
import com.fci.store.service.StoreAfterSaleService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 门店退货售后 Service：把原先控制器里的直接 SQL 收口到业务层，
 * 覆盖受理、退款测算、审批校验与回库流水。
 */
@Service
@RequiredArgsConstructor
public class StoreAfterSaleServiceImpl implements StoreAfterSaleService {

    private final JdbcTemplate jdbcTemplate;
    private final RemoteEmployeeService remoteEmployeeService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> accept(Map<String, Object> body) {
        Long orderId = asLong(body.get("orderId"));
        if (orderId == null) {
            throw new BizException("STR_001", "orderId 必填");
        }
        Long memberId = asLong(body.get("memberId"));
        Long storeId = asLong(body.get("storeId"));
        BigDecimal amount = asDecimal(body.get("amount"));
        String ticketNo = "AS" + System.currentTimeMillis();
        jdbcTemplate.update("INSERT INTO oms_after_sale_ticket(ticket_no,order_id,member_id,store_id,type,source_channel,"
                        + "apply_reason,final_amount,status,create_time,update_time,is_deleted) VALUES(?,?,?,?,?,?,?,?,?,?,?,0)",
                ticketNo, orderId, memberId, storeId,
                asInt(body.get("type")) == 0 ? 1 : asInt(body.get("type")), 2,
                str(body.get("reason")), amount, 0, LocalDateTime.now(), LocalDateTime.now());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ticketNo", ticketNo);
        result.put("orderId", orderId);
        result.put("refundableAmount", amount);
        result.put("status", 0);
        return result;
    }

    @Override
    public Map<String, Object> refundPreview(Long ticketId, BigDecimal requestedAmount) {
        Map<String, Object> ticket = jdbcTemplate.queryForMap(
                "SELECT id,ticket_no,order_id,final_amount,status FROM oms_after_sale_ticket WHERE id=?", ticketId);
        BigDecimal finalAmount = asDecimal(ticket.get("final_amount"));
        BigDecimal requested = requestedAmount == null ? finalAmount : requestedAmount;
        BigDecimal refundable = requested.min(finalAmount).max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ticketId", ticketId);
        result.put("ticketNo", ticket.get("ticket_no"));
        result.put("orderId", ticket.get("order_id"));
        result.put("finalAmount", finalAmount);
        result.put("refundableAmount", refundable);
        result.put("requiresApproval", refundable.compareTo(new BigDecimal("100.00")) > 0);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean approve(Long ticketId, Long approvalId, Long approverEmpId) {
        if (approvalId == null) {
            throw new BizException("STR_004", "退货审批单不能为空");
        }
        Boolean approved = remoteEmployeeService.checkApproved(String.valueOf(approvalId)).getData();
        if (!Boolean.TRUE.equals(approved)) {
            throw new BizException("STR_005", "退货审批未通过");
        }
        int updated = jdbcTemplate.update("UPDATE oms_after_sale_ticket SET status=1,update_time=? WHERE id=?",
                LocalDateTime.now(), ticketId);
        if (updated == 0) {
            throw new BizException("STR_006", "售后工单不存在");
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int writeBackStock(Long ticketId) {
        Map<String, Object> ticket = jdbcTemplate.queryForMap(
                "SELECT order_id,store_id FROM oms_after_sale_ticket WHERE id=?", ticketId);
        Long orderId = asLong(ticket.get("order_id"));
        Long storeId = asLong(ticket.get("store_id"));
        List<Map<String, Object>> items = jdbcTemplate.queryForList(
                "SELECT sku_id,batch_id,qty FROM oms_order_item WHERE order_id=?", orderId);
        int changed = 0;
        for (Map<String, Object> item : items) {
            Long skuId = asLong(item.get("sku_id"));
            Long batchId = asLong(item.get("batch_id"));
            BigDecimal qty = asDecimal(item.get("qty"));
            jdbcTemplate.update("UPDATE stk_inventory SET available_qty=available_qty+?,shelf_qty=shelf_qty+?,"
                    + "version=version+1,update_time=? WHERE sku_id=? AND store_id=? AND is_deleted=0",
                    qty, qty, LocalDateTime.now(), skuId, storeId);
            jdbcTemplate.update("INSERT INTO stk_inventory_log(sku_id,store_id,batch_id,change_type,before_qty,change_qty,"
                            + "after_qty,ref_type,ref_no,remark,create_time) VALUES(?,?,?,?,0,?,?,?,?,?,?)",
                    skuId, storeId, batchId, 11, qty, qty, "AFTER_SALE", String.valueOf(ticketId),
                    "退货回库", LocalDateTime.now());
            changed++;
        }
        return changed;
    }

    private static Long asLong(Object value) {
        return value == null ? null : value instanceof Number n ? n.longValue() : Long.parseLong(String.valueOf(value));
    }

    private static int asInt(Object value) {
        return value == null ? 0 : value instanceof Number n ? n.intValue() : Integer.parseInt(String.valueOf(value));
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static BigDecimal asDecimal(Object value) {
        return value == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(value));
    }
}