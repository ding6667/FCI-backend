package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 售后核定结果（标准应赔、快赔、是否需审批、初步定责）。
 *
 * @author fci
 */
@Data
@Schema(description = "售后核定结果")
public class AssessResult implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "工单ID", example = "1")
	private Long ticketId;

	@Schema(description = "工单号", example = "AS20261201001")
	private String ticketNo;

	@Schema(description = "标准应赔额", example = "8.40")
	private BigDecimal standardAmount;

	@Schema(description = "核定金额（回写工单）", example = "8.40")
	private BigDecimal approvedAmount;

	@Schema(description = "是否走快赔免凭证", example = "false")
	private Boolean fastTrack;

	@Schema(description = "是否超标准需审批", example = "false")
	private Boolean needApproval;

	@Schema(description = "初步定责（SUPPLIER/STORE/LOGISTICS/CUSTOMER/FORCE，可空）", example = "SUPPLIER")
	private String responsibility;

	@Schema(description = "工单状态：1-处理中（已核定）", example = "1")
	private Byte status;

}