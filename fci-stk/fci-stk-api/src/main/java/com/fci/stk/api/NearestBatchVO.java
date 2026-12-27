package com.fci.stk.api;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * SKU×门店 剩余效期最近的可用批次（顾客端商品/详情/溯源引用）。
 */
public record NearestBatchVO(Long batchId, String batchNo, Integer remainingDays, LocalDate expireDate,
		Boolean nearExpiry, BigDecimal discountRate, Integer status) implements Serializable {
}