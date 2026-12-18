package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 拣货提交入参（UC-OMS-005）：逐行复秤净重/缺货申报，服务端按 BR-19 计算补差、BR-29 挂起缺货。
 *
 * @author fci
 */
@Data
@Schema(description = "拣货提交入参")
public class PickSubmitCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "拣货员员工ID", example = "1")
	private Long pickerEmpId;

	@Schema(description = "复核员员工ID", example = "1")
	private Long checkerEmpId;

	@Schema(description = "人工改重审批编号（复秤偏差超阈值时必填，用于校验改单授权）", example = "1")
	private Long approvalId;

	@Valid
	@NotEmpty(message = "拣货明细不能为空")
	@Schema(description = "逐行拣货结果")
	private List<PickLineCmd> lines;

	@Data
	@Schema(description = "拣货行结果")
	public static class PickLineCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "订单明细行ID", example = "1")
		private Long orderItemId;

		@Schema(description = "实际净重（复秤，散称必填）", example = "2.000")
		private BigDecimal netWeight;

		@Schema(description = "皮重", example = "0.020")
		private BigDecimal tareWeight;

		@Schema(description = "是否缺货", example = "false")
		private Boolean shortage;

		@Schema(description = "缺货说明/替换方案描述", example = "")
		private String shortageRemark;

	}

}
