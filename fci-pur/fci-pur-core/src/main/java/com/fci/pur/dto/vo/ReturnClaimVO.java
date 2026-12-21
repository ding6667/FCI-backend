package com.fci.pur.dto.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退供索赔出参（SCM-007）。
 */
@Data
@Schema(description = "退供索赔出参")
public class ReturnClaimVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "退供单ID", example = "1")
	private Long id;

	@Schema(description = "退供单号", example = "RC202612200001")
	private String returnNo;

	@Schema(description = "供应商ID", example = "1")
	private Long supplierId;

	@Schema(description = "关联验收单ID", example = "1")
	private Long receiptId;

	@Schema(description = "关联采购单ID", example = "1")
	private Long poId;

	@Schema(description = "不合格批次ID", example = "1")
	private Long batchId;

	@Schema(description = "SKU ID", example = "1")
	private Long skuId;

	@Schema(description = "退供数量", example = "30.000")
	private BigDecimal returnQty;

	@Schema(description = "扣款金额", example = "120.00")
	private BigDecimal deductionAmount;

	@Schema(description = "索赔金额", example = "260.00")
	private BigDecimal claimAmount;

	@Schema(description = "合计金额（扣款+索赔）", example = "380.00")
	private BigDecimal totalAmount;

	@Schema(description = "问题类型", example = "腐烂")
	private String issueType;

	@Schema(description = "退供原因", example = "到货腐烂率超阈值")
	private String reason;

	@Schema(description = "状态：0-待确认 1-已确认 2-已驳回", example = "1")
	private Byte status;

	@Schema(description = "对供应商评分扣减分值", example = "3.80")
	private BigDecimal scoreDelta;

	@Schema(description = "创建时间", example = "2026-12-20T10:00:00")
	private LocalDateTime createTime;

}