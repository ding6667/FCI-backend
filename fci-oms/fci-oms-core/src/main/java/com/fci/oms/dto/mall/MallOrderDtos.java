package com.fci.oms.dto.mall;

import com.fci.crm.dto.MallDtos.CouponOptionVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 顾客端订单出入参（M1–M5）。
 */
public final class MallOrderDtos {

	private MallOrderDtos() {
	}

	@Data
	@Schema(description = "结算行入参")
	public static class CheckoutItemCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long skuId;

		private Long storeId;

		private BigDecimal qty;

	}

	@Data
	@Schema(description = "试算/提交共用入参")
	public static class CheckoutPreviewCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private List<CheckoutItemCmd> items;

		@Schema(description = "履约方式：1-即时配送 2-到店自提")
		private Integer fulfillment;

		private Long addressId;

		private Long memberCouponId;

	}

	@Data
	@Schema(description = "提交订单入参")
	public static class CheckoutSubmitCmd extends CheckoutPreviewCmd {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "支付渠道：WECHAT / ALIPAY")
		private String payChannel;

		private String remark;

		private String idempotencyKey;

	}

	@Data
	@Schema(description = "试算明细行")
	public static class PreviewItemVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long skuId;

		private String name;

		private String iconKey;

		@Schema(description = "商品展示图地址（art_product.main_image_url，为空时前端回退 iconKey SVG）")
		private String imageUrl;

		private String spec;

		private String unit;

		private Boolean loose;

		private BigDecimal qty;

		private BigDecimal listPrice;

		private BigDecimal dealPrice;

		private Integer dealPriceType;

		private Boolean nearExpiry;

		private BigDecimal originalLineAmount;

		private BigDecimal lineSaving;

		@Schema(description = "临期/活动价让利（非会员价优惠，成交价低于原价的部分）")
		private BigDecimal linePromoSaving;

		private BigDecimal lineAmount;

	}

	@Data
	@Schema(description = "试算门店组")
	public static class PreviewGroupVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long storeId;

		private String storeName;

		private Boolean pickupOnly;

		private String fulfillmentText;

		private List<PreviewItemVO> items;

		private BigDecimal subtotal;

		private BigDecimal saving;

		@Schema(description = "临期/活动价让利合计")
		private BigDecimal promoSaving;

		private BigDecimal afterMember;

		private BigDecimal deliveryFee;

		private BigDecimal afterFee;

		private BigDecimal couponAllocated;

		private BigDecimal payable;

	}

	@Data
	@Schema(description = "试算地址")
	public static class PreviewAddressVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long id;

		private String tag;

		private String receiverName;

		private String phone;

		private String phoneMask;

		private String detail;

		private Boolean isDefault;

	}

	@Data
	@Schema(description = "试算 ETA")
	public static class EtaVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Integer deliveryMinutes;

		private Integer pickupMinutes;

		private String etaTimeText;

	}

	@Data
	@Schema(description = "试算结果")
	public static class CheckoutPreviewVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Integer fulfillment;

		private Boolean hasDelivery;

		private Boolean split;

		private Integer storeCount;

		private List<String> pickupOnlyStoreNames;

		private List<PreviewGroupVO> groups;

		private BigDecimal subtotal;

		private BigDecimal saving;

		@Schema(description = "临期/活动价让利合计")
		private BigDecimal promoSaving;

		private BigDecimal couponDiscount;

		private BigDecimal deliveryFee;

		private BigDecimal totalPayable;

		private BigDecimal totalSaved;

		private String memberLevelName;

		private BigDecimal pointsRate;

		private Boolean promoApplied;

		private BigDecimal afterMemberTotal;

		private CouponSelection coupon;

		private String couponRejectedReason;

		private List<CouponOptionVO> availableCoupons;

		private Integer usableCouponCount;

		private EtaVO eta;

		private PreviewAddressVO address;

		private Integer remarkMaxLength;

	}

	@Data
	@Schema(description = "已选优惠券")
	public static class CouponSelection implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long memberCouponId;

		private String couponName;

		private BigDecimal discountAmount;

	}

	@Data
	@Schema(description = "提交结果-单张订单")
	public static class SubmitOrderVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private String orderNo;

		private Long orderId;

		private Long storeId;

		private String storeName;

		private Integer fulfillment;

		private String fulfillmentText;

		private Integer status;

		private String statusText;

		private BigDecimal payableAmount;

		private String payNo;

		private Integer payStatus;

		private String pickupCode;

		private String etaText;

		private String itemsText;

	}

	@Data
	@Schema(description = "提交结果")
	public static class MallSubmitVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Boolean split;

		private Integer orderCount;

		private List<SubmitOrderVO> orders;

		private BigDecimal totalPay;

		private BigDecimal totalSaved;

		private Integer pointsEarned;

	}

	@Data
	@Schema(description = "订单卡片（顾客端列表）")
	public static class OrderCardVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private String orderNo;

		private Long storeId;

		private String storeName;

		private String channelText;

		private Integer status;

		private String statusText;

		private String statusGroup;

		private Integer orderType;

		private String fulfillmentText;

		private List<ItemThumbVO> itemThumbs;

		private String itemsText;

		private Integer totalQty;

		private BigDecimal amount;

		private String createTimeText;

		private String etaText;

		private String pickupCode;

		private String payNo;

	}

	@Data
	@Schema(description = "订单缩略图")
	public static class ItemThumbVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long skuId;

		private String iconKey;

	}

	@Data
	@Schema(description = "订单明细行（详情）")
	public static class OrderItemLineVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long orderItemId;

		private Long skuId;

		private String name;

		private String iconKey;

		private String spec;

		private String unit;

		private Boolean loose;

		private BigDecimal qty;

		private BigDecimal dealPrice;

		private BigDecimal lineAmount;

	}

	@Data
	@Schema(description = "订单进度步骤")
	public static class OrderStepVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private String key;

		private String label;

		private Boolean done;

		private String timeText;

		private String desc;

	}

	@Data
	@Schema(description = "订单状态日志")
	public static class OrderLogVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private String event;

		private Integer toStatus;

		private String timeText;

	}

	@Data
	@Schema(description = "订单详情")
	public static class OrderDetailVO extends OrderCardVO {

		@Serial
		private static final long serialVersionUID = 1L;

		private List<OrderItemLineVO> items;

		private List<OrderStepVO> steps;

		private List<OrderLogVO> logs;

		private String remark;

		private String receiverName;

		private String receiverPhoneMask;

		private String receiverAddress;

		private String receiverPhone;

	}

	@Data
	@Schema(description = "个人中心订单计数")
	public static class OrderCountsVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Integer unpaid;

		private Integer preparing;

		private Integer delivering;

		private Integer done;

	}

}