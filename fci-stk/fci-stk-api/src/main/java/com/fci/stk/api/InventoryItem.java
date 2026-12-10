package com.fci.stk.api;

import java.math.BigDecimal;

/**
 * 门店库存列表条目（供补货建议等跨域消费）。
 *
 * @author fci
 */
public record InventoryItem(Long skuId, BigDecimal availableQty, BigDecimal safetyQty) {
}