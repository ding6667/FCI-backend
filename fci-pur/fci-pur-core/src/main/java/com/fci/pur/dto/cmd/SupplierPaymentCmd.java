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
 * 供应商账期付款入参（SCM-008）。
 */
@Data
@Schema(description = "供应商账期付款入参")
public class SupplierPaymentCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "付款金额不能为空")
	@DecimalMin(value = "0.01", message = "付款金额必须大于 0")
	@Schema(description = "本次付款金额", example = "1000.00")
	private BigDecimal amount;

	@NotNull(message = "付款日期不能为空")
	@Schema(description = "付款日期", example = "2026-12-31")
	private LocalDate payDate;

	@Schema(description = "付款方式：TRANSFER/CASH", example = "TRANSFER")
	private String payMethod;

}