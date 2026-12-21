package com.fci.pur.dto.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 供应商账期付款记录出参（SCM-008）。
 */
@Data
@Schema(description = "供应商账期付款记录出参")
public class SupplierPaymentVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "付款单ID", example = "1")
	private Long id;

	@Schema(description = "付款单号", example = "SP202612310001")
	private String paymentNo;

	@Schema(description = "对账单ID", example = "1")
	private Long statementId;

	@Schema(description = "供应商ID", example = "1")
	private Long supplierId;

	@Schema(description = "本次付款金额", example = "10000.00")
	private BigDecimal amount;

	@Schema(description = "付款日期", example = "2026-12-31")
	private LocalDate payDate;

	@Schema(description = "付款方式", example = "TRANSFER")
	private String payMethod;

	@Schema(description = "状态：1-成功 2-失败", example = "1")
	private Byte status;

	@Schema(description = "创建时间", example = "2026-12-31T18:00:00")
	private LocalDateTime createTime;

}