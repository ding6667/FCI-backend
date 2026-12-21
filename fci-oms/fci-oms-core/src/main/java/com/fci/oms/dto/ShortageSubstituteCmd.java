package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 缺货等价替换入参（REQ-ORDER-010、BR-11）：携顾客授权对缺货行替换 SKU 并结算差额。
 *
 * @author fci
 */
@Data
@Schema(description = "缺货等价替换入参")
public class ShortageSubstituteCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "顾客授权方式：1-线上授权 2-当面授权 3-客服代授权", example = "1", defaultValue = "1")
	private Integer authorizeType = 1;

	@Schema(description = "授权凭证（授权记录号/工单号/通话流水）", example = "AUTH20261201001")
	private String authorizeRef;

	@Schema(description = "备注", example = "顾客同意换同价 B 品牌")
	private String remark;

	@Valid
	@NotEmpty(message = "替换明细不能为空")
	@Schema(description = "逐行替换结果")
	private List<SubstituteLine> lines;

	@Data
	@Schema(description = "替换行")
	public static class SubstituteLine implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@NotNull(message = "订单明细行ID不能为空")
		@Schema(description = "订单明细行ID", example = "1")
		private Long orderItemId;

		@NotNull(message = "替换SKU不能为空")
		@Schema(description = "替换后的SKU ID（等价品）", example = "2")
		private Long replaceSkuId;

		@NotNull(message = "替换单价不能为空")
		@Schema(description = "替换SKU成交单价（散称为元/500g）", example = "12.80")
		private BigDecimal replaceUnitPrice;

		@Schema(description = "替换数量（散称为净重kg，计件为件数；为空取原行实际/下单量）", example = "2.000")
		private BigDecimal replaceQty;

	}

}