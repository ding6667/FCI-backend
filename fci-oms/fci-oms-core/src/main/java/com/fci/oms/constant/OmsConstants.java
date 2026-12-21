package com.fci.oms.constant;

/**
 * 备货交付与售后域常量：订单八态状态机、支付/拣货/配送/售后子状态与业务规则编码
 * （SCM 设计文档 §2.2、错误码字典 OMS_001~OMS_012）。
 *
 * @author fci
 */
public final class OmsConstants {

	private OmsConstants() {
	}

	/** 订单状态（DI-10）：0-待支付 1-已支付 2-待拣货 3-拣货中 4-配送中 5-待自提 6-已完成 7-已取消 8-售后中。 */
	public static final byte ORDER_UNPAID = 0;

	public static final byte ORDER_PAID = 1;

	public static final byte ORDER_WAIT_PICK = 2;

	public static final byte ORDER_PICKING = 3;

	public static final byte ORDER_DELIVERING = 4;

	public static final byte ORDER_WAIT_SELF_PICKUP = 5;

	public static final byte ORDER_FINISHED = 6;

	public static final byte ORDER_CANCELLED = 7;

	public static final byte ORDER_AFTER_SALE = 8;

	/** 支付状态：0-未支付 1-支付中 2-已支付 3-部分退款 4-已全额退款。 */
	public static final byte PAY_UNPAID = 0;

	public static final byte PAY_PAYING = 1;

	public static final byte PAY_PAID = 2;

	public static final byte PAY_PARTIAL_REFUND = 3;

	public static final byte PAY_FULL_REFUND = 4;

	/** 下单渠道：1-门店POS 2-自营小程序 3-美团 4-饿了么 5-抖音。 */
	public static final byte CHANNEL_POS = 1;

	public static final byte CHANNEL_MINI = 2;

	/** 订单类型：1-即时配送 2-到店自提 3-店内消费。 */
	public static final byte ORDER_TYPE_DELIVERY = 1;

	public static final byte ORDER_TYPE_SELF_PICKUP = 2;

	/** 计量方式：1-散称按重 2-计件。 */
	public static final byte WEIGH_BY_WEIGHT = 1;

	public static final byte WEIGH_BY_PIECE = 2;

	/** 拣货任务状态：0-待拣 1-拣货中 2-待顾客确认 3-已复核 4-缺货挂起。 */
	public static final byte PICK_WAIT = 0;

	public static final byte PICK_PICKING = 1;

	public static final byte PICK_WAIT_CONFIRM = 2;

	public static final byte PICK_REVIEWED = 3;

	public static final byte PICK_SHORTAGE = 4;

	/** 配送状态：0-待派单 1-已派单 2-取货中 3-配送中 4-已送达 5-已完成 6-已取消。 */
	public static final byte DELIVERY_WAIT_DISPATCH = 0;

	public static final byte DELIVERY_DISPATCHED = 1;

	public static final byte DELIVERY_PICKING_UP = 2;

	public static final byte DELIVERY_DELIVERING = 3;

	public static final byte DELIVERY_ARRIVED = 4;

	public static final byte DELIVERY_FINISHED = 5;

	public static final byte DELIVERY_CANCELLED = 6;

	/** 签收状态：0-未签收 1-已签收 2-拒收 3-超时未签。 */
	public static final byte SIGN_UNSIGNED = 0;

	public static final byte SIGN_SIGNED = 1;

	/** 售后工单类型：1-退货退款 2-仅退款 3-坏果赔付 4-缺重退差 5-补发 6-补偿券 7-投诉。 */
	public static final byte TICKET_RETURN_REFUND = 1;

	public static final byte TICKET_REFUND_ONLY = 2;

	public static final byte TICKET_BAD_FRUIT = 3;

	public static final byte TICKET_SHORT_WEIGHT = 4;

	public static final byte TICKET_RESEND = 5;

	public static final byte TICKET_COUPON = 6;

	public static final byte TICKET_COMPLAINT = 7;

	/** 售后工单状态：0-待受理 1-处理中 2-待顾客确认 3-已完结 4-已驳回 5-已关闭。 */
	public static final byte TICKET_WAIT_ACCEPT = 0;

	public static final byte TICKET_PROCESSING = 1;

	public static final byte TICKET_WAIT_CONFIRM = 2;

	public static final byte TICKET_FINISHED = 3;

	public static final byte TICKET_REJECTED = 4;

	public static final byte TICKET_CLOSED = 5;

	/** 发起渠道（BR-23）：1-线上申请 2-到店当面 3-客服外呼 4-评价自动转。 */
	public static final byte TICKET_SRC_ONLINE = 1;

	public static final byte TICKET_SRC_INSTORE = 2;

	public static final byte TICKET_SRC_CALLOUT = 3;

	/** 退款状态：0-已发起 1-退款成功 2-退款失败 3-已退回处理 4-部分退款。 */
	public static final byte REFUND_INITIATED = 0;

	public static final byte REFUND_SUCCESS = 1;

	public static final byte REFUND_FAILED = 2;

	/** 补偿方式：1-现金/原路退 2-发放优惠券 3-补发商品 4-赠送积分。 */
	public static final byte COMP_CASH = 1;

	public static final byte COMP_COUPON = 2;

	public static final byte COMP_RESEND = 3;

	public static final byte COMP_POINTS = 4;

	/** 补偿状态：0-待发放 1-已发放 2-发放失败 3-已撤回。 */
	public static final byte COMP_WAIT = 0;

	public static final byte COMP_ISSUED = 1;

	/** 缺货替换：差额结算方式（0-无差额 1-差额退款 2-差额补收）。 */
	public static final byte SUB_SETTLE_NONE = 0;

	public static final byte SUB_SETTLE_REFUND = 1;

	public static final byte SUB_SETTLE_CHARGE = 2;

	/** 缺货替换：结算状态（0-待处理 1-成功 2-失败待补偿）。 */
	public static final byte SUB_STATUS_PENDING = 0;

	public static final byte SUB_STATUS_SUCCESS = 1;

	public static final byte SUB_STATUS_FAILED = 2;

	/** 缺货替换：顾客授权方式（1-线上 2-当面 3-客服代授权）。 */
	public static final byte SUB_AUTH_ONLINE = 1;

	public static final byte SUB_AUTH_FACE = 2;

	public static final byte SUB_AUTH_SERVICE = 3;

	/** 订单明细行状态：0-正常 1-缺货替换。 */
	public static final byte ITEM_SUB_NORMAL = 0;

	public static final byte ITEM_SUB_REPLACED = 1;

	/** BR-16：支付锁定/超时时长（分钟）。 */
	public static final int PAY_EXPIRE_MINUTES = 10;

	/** BR-19：称重补差超差比例阈值（%），超出须顾客确认。 */
	public static final int REWEIGH_CONFIRM_PERCENT = 5;

	/** BR-25：快赔免凭证金额上限（元）。 */
	public static final int FAST_TRACK_MAX_AMOUNT = 50;

	/** 错误码（错误码字典 OMS_001~OMS_012）。 */
	public static final String ERR_ORDER_NOT_FOUND = "OMS_001";

	public static final String ERR_ORDER_STATUS_INVALID = "OMS_002";

	public static final String ERR_ORDER_EXPIRED = "OMS_003";

	public static final String ERR_PAY_AMOUNT_MISMATCH = "OMS_004";

	public static final String ERR_PICK_STATUS_INVALID = "OMS_005";

	public static final String ERR_REWEIGH_NEED_CONFIRM = "OMS_006";

	public static final String ERR_PICKUP_CODE_INVALID = "OMS_007";

	public static final String ERR_TICKET_STATUS_INVALID = "OMS_008";

	public static final String ERR_REFUND_DUPLICATE = "OMS_009";

	public static final String ERR_COMP_NEED_APPROVAL = "OMS_010";

	public static final String ERR_DELIVERY_STATUS_INVALID = "OMS_011";

	public static final String ERR_ORDER_HAS_AFTER_SALE = "OMS_012";

}
