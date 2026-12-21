package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 缺货上报入参（REQ-ORDER-010）：拣货中发现某行缺货，登记待顾客授权替换或退款。
 *
 * @author fci
 */
@Data
@Schema(description = "缺货上报入参")
public class ShortageReportCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "缺货说明/整体备注", example = "A 级红富士缺货")
	private String remark;

	@Valid
	@NotEmpty(message = "缺货明细不能为空")
	@Schema(description = "逐行缺货申报")
	private List<ShortageLine> lines;

	@Data
	@Schema(description = "缺货行")
	public static class ShortageLine implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "订单明细行ID", example = "1")
		private Long orderItemId;

		@Schema(description = "缺货原因/可替换说明", example = "无同等规格，可换同价 B 品牌")
		private String shortageRemark;

	}

}