package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * 售后工单 VO。
 *
 * @author fci
 */
@Data
@Schema(description = "售后工单")
public class AfterSaleTicketVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "工单ID")
	private Long id;

	@Schema(description = "工单号")
	private String ticketNo;

	@Schema(description = "订单ID")
	private Long orderId;

	@Schema(description = "订单明细行ID，整单售后为空")
	private Long orderItemId;

	@Schema(description = "会员ID")
	private Long memberId;

	@Schema(description = "受理门店")
	private Long storeId;

	@Schema(description = "责任批次（追溯定责）")
	private Long batchId;

	@Schema(description = "责任供应商")
	private Long supplierId;

	@Schema(description = "类型：1-退货退款 2-仅退款 3-坏果赔付 4-缺重退差 5-补发 6-补偿券 7-投诉")
	private Byte type;

	@Schema(description = "发起渠道：1-线上申请 2-到店当面 3-客服外呼 4-评价自动转")
	private Byte sourceChannel;

	@Schema(description = "顾客描述")
	private String applyReason;

	@Schema(description = "问题占比（BR-24）")
	private BigDecimal issueRatio;

	@Schema(description = "凭证图片/复秤记录")
	private String evidenceJson;

	@Schema(description = "顾客期望赔付额")
	private BigDecimal expectAmount;

	@Schema(description = "审核核定金额")
	private BigDecimal approvedAmount;

	@Schema(description = "实际赔付金额")
	private BigDecimal finalAmount;

	@Schema(description = "是否走快赔免凭证（BR-25）")
	private Byte fastTrackFlag;

	@Schema(description = "受理时会员信用分快照")
	private Integer memberCreditScore;

	@Schema(description = "处理时限（签收后24h／线下当日）")
	private Instant deadline;

	@Schema(description = "处理人")
	private Long handlerEmpId;

	@Schema(description = "超额赔付审批")
	private Long approvalId;

	@Schema(description = "回访结论")
	private String visitResult;

	@Schema(description = "定责结论")
	private String responsibility;

	@Schema(description = "状态：0-待受理 1-处理中 2-待顾客确认 3-已完结 4-已驳回 5-已关闭")
	private Byte status;

	@Schema(description = "创建时间")
	private Instant createTime;

}
