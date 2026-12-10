package com.fci.stk.api;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * SKU 锁定中库存汇总（内部裸 JSON 响应）。
 *
 * @author fci
 */
@Schema(description = "SKU 锁定中库存汇总")
public record LockedQty(

		@Schema(description = "SKU ID", example = "101") Long skuId,

		@Schema(description = "锁定中总量 kg", example = "30.000") BigDecimal lockedQty) {
}