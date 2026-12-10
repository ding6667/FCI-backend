package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * 订单详情 VO。
 *
 * @author fci
 */
@Data
@Schema(description = "订单详情")
public class OrderVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "订单ID", example = "1")
	private Long id;

	@Schema(description = "订单号", example = "O20261201001")
	private String orderNo;

	@Schema(description = "会员ID，0为散客", example = "1")
	private Long memberId;

	@Schema(description = "履约门店ID", example = "1")
	private Long storeId;

	@Schema(description = "来源平台ID", example = "0")
	private Long platformId;

	@Schema(description = "渠道：1-门店POS 2-自营小程序 3-美团 4-饿了么 5-抖音", example = "1")
	private Byte channel;

	@Schema(description = "订单类型：1-即时配送 2-到店自提 3-店内消费", example = "1")
	private Byte orderType;

	@Schema(description = "订单状态：0-待支付 1-已支付 2-待拣货 3-拣货中 4-配送中 5-待自提 6-已完成 7-已取消 8-售后中", example = "1")
	private Byte status;

	@Schema(description = "支付状态：0-未支付 1-支付中 2-已支付 3-部分退款 4-已全额退款", example = "2")
	private Byte payStatus;

	@Schema(description = "商品金额", example = "19.80")
	private BigDecimal goodsAmount;

	@Schema(description = "优惠合计", example = "0.00")
	private BigDecimal discountAmount;

	@Schema(description = "配送费", example = "0.00")
	private BigDecimal freightAmount;

	@Schema(description = "包装/果切加工费", example = "0.00")
	private BigDecimal packAmount;

	@Schema(description = "应收金额", example = "19.80")
	private BigDecimal receivableAmount;

	@Schema(description = "实收金额", example = "19.80")
	private BigDecimal receivedAmount;

	@Schema(description = "使用的会员券实例", example = "0")
	private Long memberCouponId;

	@Schema(description = "本单使用积分数", example = "0")
	private Integer pointsUsed;

	@Schema(description = "本单获得积分（BR-31）", example = "0")
	private Integer pointsGained;

	@Schema(description = "承诺送达/自提时点（BR-15）", example = "2026-12-01 11:00:00")
	private Instant promiseArriveTime;

	@Schema(description = "实际送达/签收时间", example = "2026-12-01 11:00:00")
	private Instant arriveTime;

	@Schema(description = "完成时间", example = "2026-12-01 11:00:00")
	private Instant finishTime;

	@Schema(description = "支付超时时刻（BR-16）", example = "2026-12-01 10:10:00")
	private Instant expirePayTime;

	@Schema(description = "取消/关单原因", example = "")
	private String cancelReason;

	@Schema(description = "收货人", example = "张三")
	private String receiverName;

	@Schema(description = "收货电话（脱敏存储）", example = "13800000001")
	private String receiverPhone;

	@Schema(description = "收货地址", example = "中心店自提柜")
	private String receiverAddress;

	@Schema(description = "配送距离（公里）", example = "2.50")
	private BigDecimal deliveryDistanceKm;

	@Schema(description = "自提核销码", example = "123456")
	private String pickupCode;

	@Schema(description = "顾客备注", example = "无")
	private String remark;

	@Schema(description = "明细行")
	private List<OrderItemVO> items;

	@Schema(description = "创建时间", example = "2026-12-01 10:00:00")
	private Instant createTime;

}
