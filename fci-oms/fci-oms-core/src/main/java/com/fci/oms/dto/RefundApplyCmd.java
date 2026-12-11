package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 退款发起入参（BR-17/BR-22/BR-26/BR-31）。
 *
 * @author fci
 */
@Data
@Schema(description = "退款发起入参")
public class RefundApplyCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "售后工单ID不能为空")
	@Schema(description = "来源售后工单ID", example = "1")
	private Long ticketId;

	@NotNull(message = "退款金额不能为空")
	@Schema(description = "退款金额", example = "19.80")
	private BigDecimal refundAmount;

	@NotNull(message = "退款渠道不能为空")
	@Schema(description = "退款渠道：1-原路退回 2-现金 3-余额 4-转补偿券", example = "1")
	private Integer refundChannel;

	@Schema(description = "明细行序号（整单退款为空）", example = "1")
	private Integer lineSeq;

}
