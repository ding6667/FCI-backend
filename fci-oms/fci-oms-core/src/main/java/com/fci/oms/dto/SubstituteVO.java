package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * 缺货替换记录视图。
 *
 * @author fci
 */
@Data
@Schema(description = "缺货替换记录")
public class SubstituteVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "替换单号", example = "SUB202612011000001234")
	private String subNo;

	@Schema(description = "拣货任务号", example = "PT20261201001")
	private String taskNo;

	@Schema(description = "订单ID", example = "1")
	private Long orderId;

	@Schema(description = "订单明细行ID", example = "1")
	private Long orderItemId;

	@Schema(description = "原SKU ID", example = "1")
	private Long originalSkuId;

	@Schema(description = "替换SKU ID", example = "2")
	private Long replaceSkuId;

	@Schema(description = "计量方式：1-散称按重 2-计件", example = "1")
	private Byte weighType;

	@Schema(description = "替换数量", example = "2.000")
	private BigDecimal qty;

	@Schema(description = "原成交金额", example = "19.80")
	private BigDecimal originalAmount;

	@Schema(description = "替换单价", example = "12.80")
	private BigDecimal replaceUnitPrice;

	@Schema(description = "替换后金额", example = "25.60")
	private BigDecimal replaceAmount;

	@Schema(description = "差额（正为补收，负为退款）", example = "5.80")
	private BigDecimal diffAmount;

	@Schema(description = "结算方式：0-无差额 1-差额退款 2-差额补收", example = "2")
	private Byte settleType;

	@Schema(description = "结算状态：0-待处理 1-成功 2-失败待补偿", example = "1")
	private Byte settleStatus;

	@Schema(description = "结算凭证（退款单号/补收流水号）", example = "SUBCHARGE-SUB202612011000001234")
	private String settleRefNo;

	@Schema(description = "授权方式：1-线上 2-当面 3-客服代授权", example = "1")
	private Byte authorizeType;

	@Schema(description = "授权凭证", example = "AUTH20261201001")
	private String authorizeRef;

	@Schema(description = "创建时间", example = "2026-12-01 10:00:00")
	private Instant createTime;

}