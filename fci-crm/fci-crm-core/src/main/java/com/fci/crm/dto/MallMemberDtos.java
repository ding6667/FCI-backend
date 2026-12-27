package com.fci.crm.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 顾客端会员中心出入参（C1–C9）。
 */
public final class MallMemberDtos {

	private MallMemberDtos() {
	}

	@Data
	@Schema(description = "顾客端会员档案（个人中心）")
	public static class MemberProfileVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long memberId;

		private String memberNo;

		private String nickname;

		private String phoneMask;

		private String levelCode;

		private String levelName;

		private BigDecimal discountRate;

		private BigDecimal pointsRate;

		private Integer pointsBalance;

		private Integer pointsTotal;

		private Integer growthValue;

		private String nextLevelCode;

		private String nextLevelName;

		private Integer nextThresholdGrowth;

		private Integer growthToNext;

		private Integer growthPercent;

		private Integer usableCouponCount;

		private Integer creditScore;

		private LocalDateTime registerTime;

	}

	@Data
	@Schema(description = "券包条目")
	public static class CouponWalletItemVO implements Serializable {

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

	@Data
	@Schema(description = "我的积分流水条目")
	public static class MyPointRecordVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long id;

		private Integer changeType;

		private String changeTypeText;

		private Integer pointsChange;

		private Integer beforeBalance;

		private Integer afterBalance;

		private String source;

		private String refNo;

		private String remark;

		private LocalDateTime createTime;

		private String createTimeText;

	}

	@Data
	@Schema(description = "收货地址")
	public static class AddressVO implements Serializable {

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
	@Schema(description = "收货地址保存入参")
	public static class AddressSaveCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private String tag;

		private String receiverName;

		private String phone;

		private String detail;

		private Boolean isDefault;

	}

}