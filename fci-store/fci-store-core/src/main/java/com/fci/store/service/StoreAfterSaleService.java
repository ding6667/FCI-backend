package com.fci.store.service;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 门店退货售后：受理、退款测算、审批与库存回写。
 */
public interface StoreAfterSaleService {

    Map<String, Object> accept(Map<String, Object> body);

    Map<String, Object> refundPreview(Long ticketId, BigDecimal requestedAmount);

    boolean approve(Long ticketId, Long approvalId, Long approverEmpId);

    int writeBackStock(Long ticketId);
}