package com.fci.stk.api;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * SKU×门店可用库存（内部裸 JSON 响应，Feign 端按 VO 直接反序列化）。
 *
 * @author fci
 */
@Schema(description = "SKU×门店可用库存")
public record AvailableQty(

		@Schema(description = "SKU ID", example = "101") Long skuId,

		@Schema(description = "门店ID", example = "1") Long storeId,

		@Schema(description = "可用量（货架量−冻结量）", example = "120.000") BigDecimal availableQty,

		@Schema(description = "冻结量（锁定中/待处理）", example = "10.000") BigDecimal frozenQty,

		@Schema(description = "安全库存", example = "20.000") BigDecimal safetyQty) {
}