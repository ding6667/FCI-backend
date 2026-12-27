package com.fci.crm.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 顾客端（小程序）会员域跨服务契约：会员简报、券可选列表、券解锁。
 */
public final class MallDtos {

	private MallDtos() {
	}

	@Data
	@Schema(description = "会员简报（鉴权/订单域引用）")
	public static class MemberBriefVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long memberId;

		private String memberNo;

		private String nickname;

		private String levelCode;

		private String levelName;

		private BigDecimal discountRate;

		private BigDecimal pointsRate;

		private Integer status;

	}

	@Data
	@Schema(description = "确认订单-优惠券可选视图")
	public static class CouponOptionVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long memberCouponId;

		private String couponName;

		private Integer couponType;

		private BigDecimal discountAmount;

		private BigDecimal discountRate;

		private BigDecimal thresholdAmount;

		private String scopeText;

		private String validToText;

		private Boolean usable;

		private String reason;

		private String restrictionText;

	}

	@Data
	@Schema(description = "券按实例解锁（下单失败补偿）")
	public static class CouponUnlockCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long memberCouponId;

	}

	@Data
	@Schema(description = "会员收货地址（订单域/鉴权引用）")
	public static class MemberAddressVO implements Serializable {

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
	@Schema(description = "会员资产摘要（AI 问果只读查询：积分/等级/成长值/可用券数）")
	public static class MemberWalletVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long memberId;

		private String nickname;

		private String levelCode;

		private String levelName;

		private BigDecimal discountRate;

		private BigDecimal pointsRate;

		private Integer pointsBalance;

		private Integer pointsTotal;

		private Integer growthValue;

		private String nextLevelName;

		private Integer growthToNext;

		private Integer usableCouponCount;

	}

	@Data
	@Schema(description = "会员券包条目（AI 问果只读查询）")
	public static class MemberCouponBriefVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long memberCouponId;

		private String couponName;

		private Integer couponType;

		private BigDecimal discountAmount;

		private BigDecimal discountRate;

		private BigDecimal thresholdAmount;

		private String scopeText;

		private String validToText;

		private Integer status;

		private String statusText;

		private String restrictionText;

	}

}