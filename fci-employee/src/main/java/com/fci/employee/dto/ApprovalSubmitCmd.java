package com.fci.employee.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 审批提交入参（design.md §2.2 C-SVC-APR@1）。
 *
 * @author fci
 */
@Data
public class ApprovalSubmitCmd {

	/**
	 * 业务类型：PRICE/WASTE/REFUND/RETURN/WEIGHT/TRANSFER/PURCHASE/EXPIRY/INVOICE
	 */
	@NotBlank(message = "业务类型必填")
	private String bizType;

	@NotNull(message = "业务单据ID必填")
	private Long bizId;

	private String bizNo;

	@NotNull(message = "申请人必填")
	private Long applyEmpId;

	@NotNull(message = "申请金额必填")
	@DecimalMin(value = "0", message = "申请金额不能小于0")
	private BigDecimal applyAmount;

	/**
	 * 业务快照原文
	 */
	@NotBlank(message = "业务快照必填")
	private String snapshotJson;

}