package com.fci.crm.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户行为采集域出入参容器（BEHAV-001/002/004/005）：事件上报 / 查询 / BI 数据集 / 授权。
 */
public final class BehaviorDtos {

	private BehaviorDtos() {
	}

	@Data
	@Schema(description = "行为事件采集上报入参")
	public static class BehaviorEventReportCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "事件类型：ORDER/PAY/PICKUP/REVIEW/REFUND（亦支持中文下单/支付/自提/评价/退货）",
				example = "ORDER", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "事件类型不能为空")
		private String eventType;

		@Schema(description = "会员ID（可空，匿名上报不传）", example = "1")
		private Long memberId;

		@Schema(description = "会员标准编码（空则按 memberId 生成）", example = "M00000001")
		private String memberCode;

		@Schema(description = "SKU ID", example = "1001")
		private Long skuId;

		@Schema(description = "SKU 标准编码（空则按 skuId 生成）", example = "SKU1001")
		private String skuCode;

		@Schema(description = "门店ID", example = "2001")
		private Long storeId;

		@Schema(description = "门店标准编码（空则按 storeId 生成）", example = "STORE2001")
		private String storeCode;

		@Schema(description = "原始渠道标识", example = "小程序")
		private String channel;

		@Schema(description = "渠道标准编码（空则由 channel 归一化，缺省 UNKNOWN）", example = "MP")
		private String channelCode;

		@Schema(description = "事件关联金额", example = "128.00")
		private BigDecimal amount;

		@Schema(description = "事件发生时间，空则取入库时间", example = "2026-12-21 10:00:00")
		private LocalDateTime occurTime;

		@Schema(description = "授权状态：0-未授权 1-已授权 2-已撤回。为 2 时直接匿名化落库", example = "1", defaultValue = "1")
		private Integer consentStatus = 1;

		@Schema(description = "匿名化标记：0-否 1-是（显式置 1 时按匿名落库）", example = "0", defaultValue = "0")
		private Integer anonymized = 0;

		@Schema(description = "原始报文（JSON，匿名化后不落库）", example = "{\"page\":\"detail\"}")
		private String rawPayload;

		@Schema(description = "幂等键，同一键重复上报返回首次结果", example = "evt-20261221-0001",
				requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "幂等键不能为空")
		private String idempotentKey;

	}

	@Data
	@Schema(description = "行为事件分页查询条件")
	public static class BehaviorEventQuery implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "当前页码", example = "1", defaultValue = "1")
		private long current = 1;

		@Schema(description = "每页条数", example = "10", defaultValue = "10")
		private long size = 10;

		@Schema(description = "事件类型标准码：ORDER/PAY/PICKUP/REVIEW/REFUND", example = "ORDER")
		private String eventType;

		@Schema(description = "会员ID", example = "1")
		private Long memberId;

		@Schema(description = "事件发生时间下限（含）", example = "2026-12-01 00:00:00")
		private LocalDateTime startTime;

		@Schema(description = "事件发生时间上限（含）", example = "2026-12-31 23:59:59")
		private LocalDateTime endTime;

		@Schema(description = "渠道标准编码", example = "MP")
		private String channelCode;

	}

	@Data
	@Schema(description = "行为事件视图")
	public static class BehaviorEventVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "事件ID", example = "1")
		private Long id;

		@Schema(description = "事件类型标准码", example = "ORDER")
		private String eventType;

		@Schema(description = "会员ID（匿名化后为空）", example = "1")
		private Long memberId;

		@Schema(description = "会员标准编码", example = "M00000001")
		private String memberCode;

		@Schema(description = "SKU ID", example = "1001")
		private Long skuId;

		@Schema(description = "SKU 标准编码", example = "SKU1001")
		private String skuCode;

		@Schema(description = "门店ID", example = "2001")
		private Long storeId;

		@Schema(description = "门店标准编码", example = "STORE2001")
		private String storeCode;

		@Schema(description = "原始渠道标识", example = "小程序")
		private String channel;

		@Schema(description = "渠道标准编码", example = "MP")
		private String channelCode;

		@Schema(description = "事件金额", example = "128.00")
		private BigDecimal amount;

		@Schema(description = "事件发生时间", example = "2026-12-21 10:00:00")
		private LocalDateTime occurTime;

		@Schema(description = "授权状态：0-未授权 1-已授权 2-已撤回", example = "1")
		private Integer consentStatus;

		@Schema(description = "匿名化标记：0-否 1-是", example = "0")
		private Integer anonymized;

		@Schema(description = "入库时间", example = "2026-12-21 10:00:01")
		private LocalDateTime createTime;

	}

	@Data
	@Schema(description = "BI 标准化数据集查询条件")
	public static class BehaviorDatasetQuery implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "当前页码（分页模式有效）", example = "1", defaultValue = "1")
		private long current = 1;

		@Schema(description = "每页条数（分页模式有效）", example = "100", defaultValue = "100")
		private long size = 100;

		@Schema(description = "是否全量导出（true 时忽略分页，按 limit 截断）", example = "false", defaultValue = "false")
		private boolean export = false;

		@Schema(description = "导出行数上限（默认 5000，最大 20000）", example = "5000", defaultValue = "5000")
		private Integer limit = 5000;

		@Schema(description = "事件类型标准码", example = "ORDER")
		private String eventType;

		@Schema(description = "会员ID", example = "1")
		private Long memberId;

		@Schema(description = "事件发生时间下限（含）", example = "2026-12-01 00:00:00")
		private LocalDateTime startTime;

		@Schema(description = "事件发生时间上限（含）", example = "2026-12-31 23:59:59")
		private LocalDateTime endTime;

		@Schema(description = "渠道标准编码", example = "MP")
		private String channelCode;

	}

	@Data
	@Schema(description = "BI 标准化数据集")
	public static class BehaviorDatasetVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "符合条件的总行数", example = "12000")
		private long total;

		@Schema(description = "标准化数据行", example = "[]")
		private List<BehaviorDatasetRow> rows;

		@Schema(description = "导出是否因上限被截断", example = "false")
		private boolean truncated;

	}

	@Data
	@Schema(description = "BI 标准化数据行（仅标准化编码，不含原始报文/敏感字段）")
	public static class BehaviorDatasetRow implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "事件ID", example = "1")
		private Long eventId;

		@Schema(description = "事件类型标准码", example = "ORDER")
		private String eventType;

		@Schema(description = "会员标准编码", example = "M00000001")
		private String memberCode;

		@Schema(description = "SKU 标准编码", example = "SKU1001")
		private String skuCode;

		@Schema(description = "门店标准编码", example = "STORE2001")
		private String storeCode;

		@Schema(description = "渠道标准编码", example = "MP")
		private String channelCode;

		@Schema(description = "事件金额", example = "128.00")
		private BigDecimal amount;

		@Schema(description = "事件发生时间", example = "2026-12-21 10:00:00")
		private LocalDateTime occurTime;

		@Schema(description = "是否已授权：0-否 1-是", example = "1")
		private Integer consented;

		@Schema(description = "匿名化标记：0-否 1-是", example = "0")
		private Integer anonymized;

	}

	@Data
	@Schema(description = "行为授权/撤回入参")
	public static class BehaviorConsentCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "会员ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "会员ID不能为空")
		private Long memberId;

		@Schema(description = "授权状态：1-授权 2-撤回（撤回触发历史事件匿名化）", example = "1",
				requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "授权状态不能为空")
		private Integer consentStatus;

		@Schema(description = "授权用途（最小必要）", example = "个性化推荐")
		private String purpose;

		@Schema(description = "授权来源渠道", example = "MP")
		private String source;

		@Schema(description = "备注", example = "用户在设置页撤回")
		private String remark;

		@Schema(description = "幂等键（可空）", example = "consent-20261221-0001")
		private String idempotentKey;

	}

	@Data
	@Schema(description = "行为授权处理结果")
	public static class BehaviorConsentVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "授权留痕ID", example = "1")
		private Long id;

		@Schema(description = "会员ID", example = "1")
		private Long memberId;

		@Schema(description = "授权状态：1-授权 2-撤回", example = "2")
		private Integer consentStatus;

		@Schema(description = "授权用途", example = "个性化推荐")
		private String purpose;

		@Schema(description = "授权来源渠道", example = "MP")
		private String source;

		@Schema(description = "备注", example = "用户在设置页撤回")
		private String remark;

		@Schema(description = "本次因撤回而被匿名化的历史事件数", example = "15")
		private int anonymizedEventCount;

		@Schema(description = "留痕时间", example = "2026-12-21 10:00:00")
		private LocalDateTime createTime;

	}

}