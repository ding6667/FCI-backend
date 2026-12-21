package com.fci.fin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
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
 * BI 与报表出入参容器（REQ-BI-001～007）。
 */
public final class BiDtos {

	private BiDtos() {
	}

	@Data
	@Schema(description = "指标查询条件")
	public static class MetricQuery implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "当前页码", example = "1", defaultValue = "1")
		private long current = 1;

		@Schema(description = "每页条数", example = "10", defaultValue = "10")
		private long size = 10;

		@Schema(description = "指标编码（BI+3位）", example = "BI001")
		private String metricCode;

		@Schema(description = "指标类别：SALES/STOCK/WASTE/STOCKOUT/MEMBER/PROFIT", example = "SALES")
		private String metricType;

		@Schema(description = "状态：0-停用 1-启用", example = "1")
		private Integer status;

	}

	@Data
	@Schema(description = "指标定义视图")
	public static class MetricVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "指标ID", example = "1")
		private Long id;

		@Schema(description = "指标编码", example = "BI001")
		private String metricCode;

		@Schema(description = "指标名称", example = "销售额")
		private String metricName;

		@Schema(description = "指标类别", example = "SALES")
		private String metricType;

		@Schema(description = "口径公式", example = "SUM(oms_order.received_amount) 按营业日/门店/渠道汇总")
		private String calcFormula;

		@Schema(description = "单位", example = "元")
		private String unit;

		@Schema(description = "下钻维度 JSON", example = "[\"store\",\"region\",\"channel\",\"time\"]")
		private String dimJson;

		@Schema(description = "来源表", example = "fin_rpt_daily_sales")
		private String sourceTables;

		@Schema(description = "刷新频率", example = "DAILY")
		private String refreshFreq;

		@Schema(description = "归口部门", example = "财务部")
		private String ownerDept;

		@Schema(description = "口径版本", example = "1")
		private String version;

		@Schema(description = "状态：0-停用 1-启用", example = "1")
		private Integer status;

		@Schema(description = "创建时间", example = "2026-12-01 10:00:00")
		private LocalDateTime createTime;

	}

	@Data
	@Schema(description = "销售报表查询条件")
	public static class SalesQuery implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "开始日期", example = "2026-12-01", requiredMode = Schema.RequiredMode.REQUIRED)
		private LocalDate dateFrom;

		@Schema(description = "结束日期", example = "2026-12-01", requiredMode = Schema.RequiredMode.REQUIRED)
		private LocalDate dateTo;

		@Schema(description = "门店ID，空表示全部门店", example = "1")
		private Long storeId;

		@Schema(description = "订单渠道：1-门店POS 2-自营小程序 3-美团 4-饿了么 5-抖音", example = "1")
		private Integer channel;

	}

	@Data
	@Schema(description = "按日销售汇总行")
	public static class DailySalesRow implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "统计日期", example = "2026-12-01")
		private LocalDate statDate;

		@Schema(description = "销售额", example = "29.70")
		private BigDecimal saleAmount;

		@Schema(description = "成本额", example = "18.00")
		private BigDecimal costAmount;

		@Schema(description = "毛利", example = "11.70")
		private BigDecimal grossProfit;

		@Schema(description = "毛利率(%)", example = "39.39")
		private BigDecimal grossMargin;

		@Schema(description = "订单笔数", example = "2")
		private long orderCount;

		@Schema(description = "会员购买人数", example = "1")
		private long memberCount;

		@Schema(description = "新会员数", example = "1")
		private long newMemberCount;

		@Schema(description = "损耗额", example = "0.00")
		private BigDecimal wasteAmount;

	}

	@Data
	@Schema(description = "损耗报表查询条件")
	public static class WastageQuery implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "开始日期", example = "2026-12-01")
		private LocalDate dateFrom;

		@Schema(description = "结束日期", example = "2026-12-01")
		private LocalDate dateTo;

		@Schema(description = "门店ID", example = "1")
		private Long storeId;

		@Schema(description = "SKU ID", example = "1")
		private Long skuId;

	}

	@Data
	@Schema(description = "批次损耗汇总行")
	public static class WastageRow implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "统计日期", example = "2026-12-01")
		private LocalDate statDate;

		@Schema(description = "门店ID", example = "1")
		private Long storeId;

		@Schema(description = "批次ID", example = "1")
		private Long batchId;

		@Schema(description = "SKU ID", example = "1")
		private Long skuId;

		@Schema(description = "供应商ID", example = "1")
		private Long supplierId;

		@Schema(description = "入库量", example = "100.000")
		private BigDecimal inQty;

		@Schema(description = "损耗量", example = "2.000")
		private BigDecimal wasteQty;

		@Schema(description = "损耗金额", example = "12.00")
		private BigDecimal wasteAmount;

		@Schema(description = "损耗率", example = "0.0200")
		private BigDecimal lossRatio;

		@Schema(description = "库龄天数", example = "1")
		private Integer stockAgeDays;

		@Schema(description = "剩余效期（天）", example = "5")
		private Integer remainingDays;

		@Schema(description = "到期未售量", example = "0.000")
		private BigDecimal expireQty;

	}

	@Data
	@Schema(description = "经营看板")
	public static class DashboardVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "统计日期", example = "2026-12-01")
		private LocalDate statDate;

		@Schema(description = "门店ID，空为全部", example = "1")
		private Long storeId;

		@Schema(description = "销售额", example = "29.70")
		private BigDecimal saleAmount;

		@Schema(description = "毛利", example = "11.70")
		private BigDecimal grossProfit;

		@Schema(description = "毛利率(%)", example = "39.39")
		private BigDecimal grossMargin;

		@Schema(description = "订单笔数", example = "2")
		private long orderCount;

		@Schema(description = "会员占比(%)", example = "50.00")
		private BigDecimal memberOrderRatio;

		@Schema(description = "损耗额", example = "0.00")
		private BigDecimal wasteAmount;

		@Schema(description = "临期批次数量（剩余效期 ≤ 3 天）", example = "0")
		private long nearExpiryBatchCount;

		@Schema(description = "热销 SKU 前五", example = "[]")
		private List<TopSku> topSkus;

	}

	@Data
	@Schema(description = "热销 SKU")
	public static class TopSku implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "SKU ID", example = "1")
		private Long skuId;

		@Schema(description = "销售额", example = "29.70")
		private BigDecimal saleAmount;

	}

	@Data
	@Schema(description = "日销售宽表上报入参（ETL 推送，幂等 upsert）")
	public static class DailySalesUpsertCmd {

		@Schema(description = "统计日期", example = "2026-12-01")
		private LocalDate statDate;

		@Schema(description = "门店ID", example = "1")
		private Long storeId;

		@Schema(description = "区域（冗余）", example = "华东")
		private String region;

		@Schema(description = "渠道：1-门店POS 2-自营小程序 3-美团 4-饿了么 5-抖音", example = "1")
		private Integer channel;

		@Schema(description = "SKU ID", example = "1")
		private Long skuId;

		@Schema(description = "分类ID", example = "1")
		private Long categoryId;

		@Schema(description = "品牌ID", example = "1")
		private Long brandId = 0L;

		@Schema(description = "销量", example = "2.000")
		private BigDecimal saleQty;

		@Schema(description = "销售净重kg", example = "2.000")
		private BigDecimal netWeight;

		@Schema(description = "销售额", example = "19.80")
		private BigDecimal saleAmount;

		@Schema(description = "优惠额", example = "0.00")
		private BigDecimal discountAmount;

		@Schema(description = "成本额", example = "12.00")
		private BigDecimal costAmount;

		@Schema(description = "毛利", example = "7.80")
		private BigDecimal grossProfit;

		@Schema(description = "订单笔数", example = "1")
		private Integer orderCount;

		@Schema(description = "会员购买人数", example = "1")
		private Integer memberCount;

		@Schema(description = "新会员数", example = "0")
		private Integer newMemberCount;

		@Schema(description = "损耗额", example = "0.00")
		private BigDecimal wasteAmount;

	}

	@Data
	@Schema(description = "批次损耗宽表上报入参（ETL 推送，幂等 upsert）")
	public static class BatchWasteUpsertCmd {

		@Schema(description = "统计日期", example = "2026-12-01")
		private LocalDate statDate;

		@Schema(description = "门店ID", example = "1")
		private Long storeId;

		@Schema(description = "批次ID", example = "1")
		private Long batchId;

		@Schema(description = "SKU ID", example = "1")
		private Long skuId;

		@Schema(description = "供应商ID", example = "1")
		private Long supplierId;

		@Schema(description = "入库量", example = "100.000")
		private BigDecimal inQty;

		@Schema(description = "已售量", example = "98.000")
		private BigDecimal soldQty;

		@Schema(description = "损耗量", example = "2.000")
		private BigDecimal wasteQty;

		@Schema(description = "在库量", example = "0.000")
		private BigDecimal stockQty;

		@Schema(description = "损耗金额", example = "12.00")
		private BigDecimal wasteAmount;

		@Schema(description = "库龄天数", example = "1")
		private Integer stockAgeDays;

		@Schema(description = "周转天数", example = "1.00")
		private BigDecimal turnoverDays;

		@Schema(description = "剩余效期（天）", example = "5")
		private Integer remainingDays;

		@Schema(description = "到期未售量", example = "0.000")
		private BigDecimal expireQty;

	}

	// ======================= BI-003 费用分摊 =======================

	@Data
	@Schema(description = "费用分摊计算入参")
	public static class CostAllocationCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "费用类型：1-券让利 2-配送补贴 3-佣金", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "费用类型不能为空")
		private Integer expenseType;

		@Schema(description = "来源单号：券实例/补贴单/佣金结算单号（用于幂等）", example = "CPN20261201001")
		private String sourceRef;

		@Schema(description = "业务日期", example = "2026-12-01", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "业务日期不能为空")
		private LocalDate bizDate;

		@Schema(description = "订单ID（订单级分摊，可空）", example = "1")
		private Long orderId;

		@Schema(description = "订单号（可空）", example = "O20261201001")
		private String orderNo;

		@Schema(description = "门店ID，0为全店口径", example = "1", defaultValue = "0")
		private Long storeId = 0L;

		@Schema(description = "分摊依据：AMOUNT 按金额 / QTY 按数量 / EVEN 均摊", example = "AMOUNT",
				defaultValue = "AMOUNT")
		private String allocBasis = "AMOUNT";

		@Schema(description = "本次分摊总额（元）", example = "30.00", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "分摊总额不能为空")
		private BigDecimal totalAmount;

		@Schema(description = "备注", example = "12月会员券让利分摊")
		private String remark;

		@Valid
		@NotEmpty(message = "分摊目标不能为空")
		@Schema(description = "分摊目标行（按目标维度给出基数）")
		private List<AllocLine> lines;

	}

	@Data
	@Schema(description = "费用分摊目标行")
	public static class AllocLine implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "SKU ID（可空，门店/订单级分摊留空）", example = "1")
		private Long skuId;

		@Schema(description = "分摊基数：AMOUNT 时为金额，QTY 时为数量，EVEN 时忽略", example = "19.80")
		private BigDecimal baseAmount;

		@Schema(description = "数量（allocBasis=QTY 时使用；为空回退 baseAmount）", example = "2.000")
		private BigDecimal qty;

	}

	@Data
	@Schema(description = "费用分摊查询条件")
	public static class CostAllocationQuery implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "当前页码", example = "1", defaultValue = "1")
		private long current = 1;

		@Schema(description = "每页条数", example = "10", defaultValue = "10")
		private long size = 10;

		@Schema(description = "费用类型：1-券让利 2-配送补贴 3-佣金", example = "1")
		private Integer expenseType;

		@Schema(description = "门店ID", example = "1")
		private Long storeId;

		@Schema(description = "SKU ID", example = "1")
		private Long skuId;

		@Schema(description = "订单号", example = "O20261201001")
		private String orderNo;

		@Schema(description = "开始业务日期", example = "2026-12-01")
		private LocalDate dateFrom;

		@Schema(description = "结束业务日期", example = "2026-12-31")
		private LocalDate dateTo;

	}

	@Data
	@Schema(description = "费用分摊明细视图")
	public static class CostAllocationVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "记录ID", example = "1")
		private Long id;

		@Schema(description = "分摊单号", example = "CA202612011000001234")
		private String allocNo;

		@Schema(description = "业务日期", example = "2026-12-01")
		private LocalDate bizDate;

		@Schema(description = "费用类型", example = "1")
		private Integer expenseType;

		@Schema(description = "来源单号", example = "CPN20261201001")
		private String sourceRef;

		@Schema(description = "订单ID", example = "1")
		private Long orderId;

		@Schema(description = "订单号", example = "O20261201001")
		private String orderNo;

		@Schema(description = "门店ID", example = "1")
		private Long storeId;

		@Schema(description = "SKU ID", example = "1")
		private Long skuId;

		@Schema(description = "分摊依据", example = "AMOUNT")
		private String allocBasis;

		@Schema(description = "分摊基数", example = "19.80")
		private BigDecimal baseAmount;

		@Schema(description = "分摊比例", example = "0.400000")
		private BigDecimal allocRatio;

		@Schema(description = "分摊金额", example = "12.00")
		private BigDecimal allocAmount;

		@Schema(description = "本次分摊总额", example = "30.00")
		private BigDecimal totalAmount;

		@Schema(description = "创建时间", example = "2026-12-01 10:00:00")
		private LocalDateTime createTime;

	}

	@Data
	@Schema(description = "费用分摊汇总行（按费用类型）")
	public static class CostAllocationSummaryVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "费用类型", example = "1")
		private Integer expenseType;

		@Schema(description = "分摊总额", example = "120.00")
		private BigDecimal totalAmount;

		@Schema(description = "明细条数", example = "8")
		private long itemCount;

	}

	// ======================= BI-008 预测与预警 =======================

	@Data
	@Schema(description = "销量预测查询条件")
	public static class ForecastQuery implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "门店ID，空为全部", example = "1")
		private Long storeId;

		@Schema(description = "品类ID，空为全部（按品类×门店×日粒度输出）", example = "1")
		private Long categoryId;

		@Schema(description = "SKU ID，空为全部", example = "1")
		private Long skuId;

		@Schema(description = "移动平均窗口天数", example = "7", defaultValue = "7")
		private Integer windowDays = 7;

		@Schema(description = "预测天数", example = "7", defaultValue = "7")
		private Integer horizonDays = 7;

	}

	@Data
	@Schema(description = "销量预测点")
	public static class ForecastPointVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "预测日期", example = "2026-12-08")
		private LocalDate statDate;

		@Schema(description = "门店ID", example = "1")
		private Long storeId;

		@Schema(description = "品类ID", example = "1")
		private Long categoryId;

		@Schema(description = "SKU ID", example = "1")
		private Long skuId;

		@Schema(description = "预测销量（移动平均）", example = "12.500")
		private BigDecimal forecastQty;

		@Schema(description = "计算依据", example = "移动平均(近7日)")
		private String basis;

	}

	@Data
	@Schema(description = "预警查询条件")
	public static class AlertQuery implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "门店ID，空为全部", example = "1")
		private Long storeId;

		@Schema(description = "库存可用天数阈值（低于则预警）", example = "3", defaultValue = "3")
		private Integer stockDaysThreshold = 3;

		@Schema(description = "会员购买人数下滑百分比阈值（流失预警）", example = "30", defaultValue = "30")
		private Integer churnDropPercent = 30;

		@Schema(description = "统计窗口天数", example = "7", defaultValue = "7")
		private Integer windowDays = 7;

	}

	@Data
	@Schema(description = "预警项")
	public static class AlertVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "预警类型：STOCK_LOW 库存不足 / CHURN_RISK 流失风险", example = "STOCK_LOW")
		private String alertType;

		@Schema(description = "预警级别：HIGH/MEDIUM/LOW", example = "HIGH")
		private String level;

		@Schema(description = "门店ID", example = "1")
		private Long storeId;

		@Schema(description = "SKU ID（库存预警时有值）", example = "1")
		private Long skuId;

		@Schema(description = "预警对象名称（门店/SKU）", example = "SKU-1")
		private String dimName;

		@Schema(description = "统计日期", example = "2026-12-07")
		private LocalDate statDate;

		@Schema(description = "指标值（可用天数 / 下滑百分比）", example = "1.20")
		private BigDecimal metricValue;

		@Schema(description = "阈值", example = "3")
		private BigDecimal threshold;

		@Schema(description = "处置建议", example = "立即补货或下架停售")
		private String suggestion;

	}

}