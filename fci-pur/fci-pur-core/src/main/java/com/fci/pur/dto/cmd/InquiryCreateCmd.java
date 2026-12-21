package com.fci.pur.dto.cmd;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 询价单创建入参（SCM-002）。
 */
@Data
@Schema(description = "询价单创建入参")
public class InquiryCreateCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "门店不能为空")
	@Schema(description = "询价门店/仓ID", example = "1")
	private Long storeId;

	@NotNull(message = "SKU 不能为空")
	@Schema(description = "询价 SKU ID", example = "1")
	private Long skuId;

	@NotNull(message = "采购数量不能为空")
	@DecimalMin(value = "0.001", message = "采购数量必须大于 0")
	@Schema(description = "计划采购数量kg/件", example = "500.000")
	private BigDecimal purchaseQty;

	@Schema(description = "期望到货日期", example = "2026-12-20")
	private LocalDate expectArriveDate;

	@Schema(description = "备注", example = "冬季猕猴桃询价")
	private String remark;

}