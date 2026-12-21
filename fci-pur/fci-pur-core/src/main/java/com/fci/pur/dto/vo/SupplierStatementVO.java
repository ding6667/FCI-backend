package com.fci.pur.dto.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 供应商对账单出参（含付款记录，SCM-008）。
 */
@Data
@Schema(description = "供应商对账单出参")
public class SupplierStatementVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "对账单ID", example = "1")
	private Long id;

	@Schema(description = "对账单号", example = "SS202612310001")
	private String statementNo;

	@Schema(description = "供应商ID", example = "1")
	private Long supplierId;

	@Schema(description = "对账期间起", example = "2026-12-01")
	private LocalDate periodStart;

	@Schema(description = "对账期间止", example = "2026-12-31")
	private LocalDate periodEnd;

	@Schema(description = "实收应付基数", example = "23400.00")
	private BigDecimal receiptAmount;

	@Schema(description = "索赔扣减", example = "380.00")
	private BigDecimal claimAmount;

	@Schema(description = "应付金额", example = "23020.00")
	private BigDecimal payableAmount;

	@Schema(description = "已付金额", example = "10000.00")
	private BigDecimal paidAmount;

	@Schema(description = "账期天数", example = "15")
	private Integer creditDays;

	@Schema(description = "付款到期日", example = "2027-01-15")
	private LocalDate dueDate;

	@Schema(description = "状态：0-待付款 1-部分付款 2-已结清", example = "1")
	private Byte status;

	@Schema(description = "付款记录", example = "[]")
	private List<SupplierPaymentVO> payments;

	@Schema(description = "创建时间", example = "2026-12-31T18:00:00")
	private LocalDateTime createTime;

}