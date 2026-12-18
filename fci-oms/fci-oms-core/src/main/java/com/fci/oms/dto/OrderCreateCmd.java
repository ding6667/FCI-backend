package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 订单创建入参（UC-OMS-001）。明细行由 POS/小程序端携带成交快照，服务端按快照落库并复核计价。
 *
 * @author fci
 */
@Data
@Schema(description = "订单创建入参")
public class OrderCreateCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "下单渠道不能为空")
	@Schema(description = "渠道：1-门店POS 2-自营小程序 3-美团 4-饿了么 5-抖音", example = "1")
	private Integer channel;

	@Schema(description = "订单类型：1-即时配送 2-到店自提 3-店内消费", example = "1")
	private Integer orderType;

	@NotNull(message = "履约门店不能为空")
	@Schema(description = "履约/成交门店ID", example = "1")
	private Long storeId;

	@Schema(description = "会员ID，0为散客", example = "1")
	private Long memberId;

	@Schema(description = "来源平台ID，自营为0", example = "0")
	private Long platformId;

	@Valid
	@NotEmpty(message = "订单明细不能为空")
	@Schema(description = "订单明细行")
	private List<OrderItemCmd> items;

	@Schema(description = "使用的会员券实例ID", example = "0")
	private Long memberCouponId;

	@Schema(description = "本单使用积分数", example = "0")
	private Integer pointsUsed;

	@Schema(description = "配送费", example = "0.00")
	private java.math.BigDecimal freightAmount;

	@Schema(description = "包装/果切加工费", example = "0.00")
	private java.math.BigDecimal packAmount;

	@Schema(description = "收货人", example = "张三")
	private String receiverName;

	@Schema(description = "收货电话（脱敏存储）", example = "13800000001")
	private String receiverPhone;

	@Schema(description = "收货地址", example = "中心店自提柜")
	private String receiverAddress;

	@Schema(description = "配送距离（公里，BR-20 运力择优依据）", example = "2.50")
	private java.math.BigDecimal deliveryDistanceKm;

	@Schema(description = "顾客备注", example = "无")
	private String remark;

	@Schema(description = "下单幂等键，为空时取请求头 Idempotency-Key", example = "pos-20261218-0001")
	private String idempotencyKey;

}
