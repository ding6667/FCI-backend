package com.fci.stk.api;

import java.io.Serializable;
import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 补货建议因子（供 fci-pur 补货建议计算）：聚合单一 SKU 的在库可用、安全库存、近效期可售量与近 7 日销量。
 *
 * @author fci
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "补货建议因子")
public class ReplenishFactor implements Serializable {

	@Schema(description = "SKU ID", example = "101")
	private Long skuId;

	@Schema(description = "在库可用量（货架量−冻结量）", example = "12.000")
	private BigDecimal availableQty;

	@Schema(description = "安全库存", example = "20.000")
	private BigDecimal safetyQty;

	@Schema(description = "近效期可售量（剩余效期 ≤ 阈值，即将不可售，需计入缺口）", example = "5.000")
	private BigDecimal nearExpiryQty;

	@Schema(description = "近 7 日销量（扣减流水合计）", example = "42.000")
	private BigDecimal recentSalesQty;
}