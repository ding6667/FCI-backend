package com.fci.fin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 对账域出入参容器（契约 ReconciliationService，BR-26/27）。
 */
public final class ReconDtos {

	private ReconDtos() {
	}

	@Data
	@Schema(description = "平台账单明细行（模拟渠道账单文件）")
	public static class PlatformBillLine implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "平台流水号（与支付流水 platform_trade_no 匹配）", example = "4200001234202612010001")
		private String platformTradeNo;

		@Schema(description = "平台订单号（演示口径直接承载 payNo）", example = "P20261201001")
		private String orderNo;

		@Schema(description = "平台侧金额", example = "19.80", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "平台金额不能为空")
		private BigDecimal amount;

		@Schema(description = "平台手续费", example = "0.15")
		private BigDecimal fee;

		@Schema(description = "平台交易时间", example = "2026-12-01 10:00:00")
		private LocalDateTime tradeTime;

		@Schema(description = "门店ID，平台级对账为 0", example = "1", defaultValue = "0")
		private Long storeId = 0L;

		@Schema(description = "平台ID", example = "1")
		private Long platformId;

	}

	@Data
	@Schema(description = "账单导入入参")
	public static class ReconImportCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "对账日期（营业日）", example = "2026-12-01", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "对账日期不能为空")
		private LocalDate reconDate;

		@Schema(description = "渠道：WECHAT/ALIPAY/MEITUAN/ELEME/DOUYIN/CASH", example = "WECHAT",
				requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "渠道不能为空")
		private String channel;

		@Schema(description = "账单行明细",
				example = "[{\"platformTradeNo\":\"4200001234202612010001\",\"orderNo\":\"P20261201001\","
						+ "\"amount\":19.80,\"fee\":0.15,\"tradeTime\":\"2026-12-01 10:00:00\",\"storeId\":1,\"platformId\":1}]",
				requiredMode = Schema.RequiredMode.REQUIRED)
		@NotEmpty(message = "账单行不能为空")
		private List<PlatformBillLine> lines;

	}

	@Data
	@Schema(description = "对账查询条件")
	public static class ReconQuery implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "当前页码", example = "1", defaultValue = "1")
		private long current = 1;

		@Schema(description = "每页条数", example = "10", defaultValue = "10")
		private long size = 10;

		@Schema(description = "对账日期", example = "2026-12-01")
		private LocalDate reconDate;

		@Schema(description = "渠道", example = "WECHAT")
		private String channel;

		@Schema(description = "匹配状态：0-待匹配 1-已匹配 2-平台单边 3-系统单边 4-金额不符 5-挂账", example = "0")
		private Integer matchStatus;

		@Schema(description = "订单号", example = "P20261201001")
		private String orderNo;

	}

	@Data
	@Schema(description = "对账明细视图")
	public static class ReconVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "对账明细ID", example = "1")
		private Long id;

		@Schema(description = "对账明细号", example = "RE20261201WECHAT0009")
		private String reconNo;

		@Schema(description = "对账日期", example = "2026-12-01")
		private LocalDate reconDate;

		@Schema(description = "渠道", example = "WECHAT")
		private String channel;

		@Schema(description = "平台流水号", example = "4200001234202612010001")
		private String platformTradeNo;

		@Schema(description = "门店ID", example = "1")
		private Long storeId;

		@Schema(description = "系统订单ID", example = "1")
		private Long orderId;

		@Schema(description = "订单号", example = "P20261201001")
		private String orderNo;

		@Schema(description = "平台交易时间", example = "2026-12-01 10:00:00")
		private LocalDateTime tradeTime;

		@Schema(description = "平台金额", example = "19.80")
		private BigDecimal platformAmount;

		@Schema(description = "系统金额", example = "19.80")
		private BigDecimal systemAmount;

		@Schema(description = "平台手续费", example = "0.00")
		private BigDecimal platformFee;

		@Schema(description = "差异金额", example = "0.00")
		private BigDecimal diffAmount;

		@Schema(description = "匹配状态：0-待匹配 1-已匹配 2-平台单边 3-系统单边 4-金额不符 5-挂账", example = "1")
		private Integer matchStatus;

		@Schema(description = "匹配方式", example = "ORDER_NO_AMOUNT_TIME")
		private String matchMethod;

		@Schema(description = "匹配时间窗（分钟）", example = "30")
		private Integer timeWindowMinutes;

		@Schema(description = "是否已幂等补账：0-否 1-是", example = "0")
		private Integer idempotentFlag;

		@Schema(description = "进入待对账池时间", example = "2026-12-01 12:00:00")
		private LocalDateTime poolEnterTime;

		@Schema(description = "处理完成时间", example = "2026-12-01 12:30:00")
		private LocalDateTime resolveTime;

		@Schema(description = "处理人", example = "1")
		private Long handlerEmpId;

		@Schema(description = "是否触发挂账上限", example = "0")
		private Integer creditLimitHit;

		@Schema(description = "备注", example = "平台手续费口径差异")
		private String remark;

	}

	@Data
	@Schema(description = "单笔匹配结果")
	public static class MatchResultVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "对账明细ID", example = "1")
		private Long reconId;

		@Schema(description = "是否匹配成功", example = "true")
		private boolean matched;

		@Schema(description = "匹配到的系统订单ID", example = "1")
		private Long orderId;

		@Schema(description = "匹配方式", example = "ORDER_NO_AMOUNT_TIME")
		private String matchMethod;

		@Schema(description = "差异金额", example = "0.00")
		private BigDecimal diffAmount;

		@Schema(description = "匹配状态：0-待匹配 1-已匹配 2-平台单边 3-系统单边 4-金额不符 5-挂账", example = "1")
		private Integer matchStatus;

	}

	@Data
	@Schema(description = "批量匹配汇总")
	public static class MatchSummaryVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "对账日期", example = "2026-12-01")
		private LocalDate reconDate;

		@Schema(description = "总行数", example = "2")
		private long total;

		@Schema(description = "已匹配", example = "1")
		private long matched;

		@Schema(description = "平台单边", example = "1")
		private long platformOnly;

		@Schema(description = "系统单边", example = "0")
		private long systemOnly;

		@Schema(description = "金额不符", example = "0")
		private long amountDiff;

		@Schema(description = "待对账池滞留数", example = "1")
		private long pendingPoolCount;

	}

	@Data
	@Schema(description = "差异处置入参")
	public static class MarkDiffCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "差异类型：2-平台单边 3-系统单边 4-金额不符 5-挂账", example = "2",
				requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "差异类型不能为空")
		private Integer diffType;

		@Schema(description = "处置说明（必填）", example = "平台少结算 0.15 元，属手续费口径差异",
				requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "差异原因不能为空")
		private String remark;

	}

	@Data
	@Schema(description = "挂账额度")
	public static class CreditUsedVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "渠道", example = "WECHAT")
		private String channel;

		@Schema(description = "未到账累计金额", example = "9.90")
		private BigDecimal usedAmount;

		@Schema(description = "统计窗口（天）", example = "7")
		private int windowDays;

	}

}