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

	@Schema(description = "改价审批单主键（与 approvalNo 二选一，优先本项）", example = "8")
	private Long approvalId;

	@Schema(description = "改价审批单号（前端审批中心返回的 approvalNo，如 AP20261201000001；approvalId 为空时按此校验并解析主键）",
			example = "AP20261201000001")
	private String approvalNo;

}