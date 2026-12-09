package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * 退款流水 VO。
 *
 * @author fci
 */
@Data
@Schema(description = "退款流水")
public class RefundRecordVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "退款流水ID")
	private Long id;

	@Schema(description = "退款单号")
	private String refundNo;

	@Schema(description = "来源售后工单")
	private Long ticketId;

	@Schema(description = "订单ID")
	private Long orderId;

	@Schema(description = "原支付流水ID")
	private Long payId;

	@Schema(description = "会员ID")
	private Long memberId;

	@Schema(description = "退款金额")
	private BigDecimal refundAmount;

	@Schema(description = "退款渠道：1-原路退回 2-现金 3-余额 4-转补偿券")
	private Byte refundChannel;

	@Schema(description = "幂等键（订单+行+序号哈希）")
	private String idempotentKey;

	@Schema(description = "平台退款流水号")
	private String platformRefundNo;

	@Schema(description = "是否退券（BR-22）")
	private Byte couponReturned;

	@Schema(description = "同步扣回积分（BR-31）")
	private Integer pointsDeducted;

	@Schema(description = "状态：0-已发起 1-退款成功 2-退款失败 3-已退回处理 4-部分退款")
	private Byte refundStatus;

	@Schema(description = "发起时间")
	private Instant applyTime;

	@Schema(description = "到账时间")
	private Instant finishTime;

	@Schema(description = "失败原因")
	private String failReason;

}
