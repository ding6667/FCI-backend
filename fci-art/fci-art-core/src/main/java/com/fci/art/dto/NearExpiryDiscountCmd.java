package com.fci.art.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 临期折价入参（BR-05/07/14）。
 *
 * @author fci
 */
@Data
@Schema(description = "临期折价入参")
public class NearExpiryDiscountCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "批次ID不能为空")
	@Schema(description = "批次ID", example = "9")
	private Long batchId;

	@NotNull(message = "折扣率不能为空")
	@Schema(description = "折扣率，如0.7000表示七折", example = "0.7000")
	private BigDecimal rate;

	@NotNull(message = "审批单号不能为空")
	@Schema(description = "改价审批单号（BR-07 改价留痕）", example = "8")
	private Long approvalId;

}