package com.fci.pur.dto.cmd;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 退供索赔创建入参（SCM-007）。
 */
@Data
@Schema(description = "退供索赔创建入参")
public class ReturnClaimCreateCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "供应商不能为空")
	@Schema(description = "供应商ID", example = "1")
	private Long supplierId;

	@Schema(description = "关联验收单ID", example = "1")
	private Long receiptId;

	@Schema(description = "关联采购单ID", example = "1")
	private Long poId;

	@Schema(description = "不合格批次ID（STK）", example = "1")
	private Long batchId;

	@NotNull(message = "SKU 不能为空")
	@Schema(description = "SKU ID", example = "1")
	private Long skuId;

	@NotNull(message = "退供数量不能为空")
	@DecimalMin(value = "0.001", message = "退供数量必须大于 0")
	@Schema(description = "退供数量kg/件", example = "30.000")
	private BigDecimal returnQty;

	@DecimalMin(value = "0.00", message = "扣款金额不能为负")
	@Schema(description = "扣款金额", example = "120.00")
	private BigDecimal deductionAmount;

	@DecimalMin(value = "0.00", message = "索赔金额不能为负")
	@Schema(description = "索赔金额", example = "260.00")
	private BigDecimal claimAmount;

	@Schema(description = "问题类型", example = "腐烂")
	private String issueType;

	@Schema(description = "退供原因", example = "到货腐烂率超阈值")
	private String reason;

}