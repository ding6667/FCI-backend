package com.fci.employee.dto.cmd;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 审批提交入参。
 *
 * <p>
 * 面向跨模块内部调用契约（design.md §2.2 C-INNER@1）的字段为
 * {@code bizType/bizNo/amount/reason}；{@code bizId/applyEmpId/applyAmount/snapshotJson}
 * 为员工端 REST 提交的兼容字段，二选一填写。
 * </p>
 *
 * @author fci
 */
@Data
@Schema(description = "审批提交请求体")
public class ApprovalSubmitCmd {

	/**
	 * 业务类型：PRICE/WASTE/REFUND/RETURN/WEIGHT/TRANSFER/PURCHASE/EXPIRY/INVOICE
	 */
	@NotBlank(message = "业务类型必填")
	@Schema(description = "业务类型：PRICE/WASTE/REFUND/RETURN/WEIGHT/TRANSFER/PURCHASE/EXPIRY/INVOICE",
			example = "PRICE")
	private String bizType;

	@Schema(description = "业务单号（内部跨模块提交时用于幂等）", example = "BATCH-20261201-01")
	private String bizNo;

	@Schema(description = "申请金额", example = "320.00")
	private BigDecimal amount;

	@Schema(description = "申请原因/业务快照说明", example = "临期 2 天，申请折价")
	private String reason;

	@Schema(description = "业务单据ID（员工端提交时使用）", example = "1")
	private Long bizId;

	@Schema(description = "申请人员工ID（员工端提交时使用）", example = "1")
	private Long applyEmpId;

	@Schema(description = "申请金额（员工端提交兼容字段）", example = "320.00")
	private BigDecimal applyAmount;

	@Schema(description = "业务快照原文 JSON（员工端提交兼容字段）",
			example = "{\"batchNo\":\"BATCH-20261120-01\",\"goodsName\":\"红颜草莓 500g\",\"oldPrice\":39.9,\"newPrice\":19.9,\"reason\":\"临期 2 天，申请折价\"}")
	private String snapshotJson;

}