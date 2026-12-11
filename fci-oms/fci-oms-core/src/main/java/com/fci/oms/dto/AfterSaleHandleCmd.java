package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 售后工单处理入参（UC-OMS-009/010）。
 *
 * @author fci
 */
@Data
@Schema(description = "售后工单处理入参")
public class AfterSaleHandleCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "处理动作不能为空")
	@Schema(description = "处理动作：1-受理 2-提交结果待顾客确认 3-完结 4-驳回 5-关闭", example = "3")
	private Integer action;

	@Schema(description = "审核核定金额", example = "5.00")
	private BigDecimal approvedAmount;

	@Schema(description = "实际赔付金额", example = "5.00")
	private BigDecimal finalAmount;

	@Schema(description = "是否走快赔免凭证（BR-25）", example = "false")
	private Boolean fastTrack;

	@Schema(description = "定责结论：SUPPLIER/STORE/LOGISTICS/CUSTOMER/FORCE", example = "SUPPLIER")
	private String responsibility;

	@Schema(description = "责任批次（追溯定责）", example = "1")
	private Long batchId;

	@Schema(description = "责任供应商", example = "1")
	private Long supplierId;

	@Schema(description = "超额赔付审批ID（employee 审批中心返回后透传）", example = "0")
	private Long approvalId;

	@Schema(description = "处理备注/回访结论", example = "无")
	private String remark;

}
