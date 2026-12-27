package com.fci.store.api.dto;

import java.io.Serializable;

/**
 * 门店顾客端展示简报（支持配送/自提、营业时间、地址、坐标）。
 */
public record StoreMallBrief(Long storeId, String storeName, String address, String businessHours,
		Boolean supportsDelivery, Boolean supportsPickup, Integer status, java.math.BigDecimal longitude,
		java.math.BigDecimal latitude) implements Serializable {
}