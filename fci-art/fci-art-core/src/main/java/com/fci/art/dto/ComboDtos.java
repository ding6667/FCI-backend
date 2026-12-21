package com.fci.art.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 礼盒组合与拆价出入参（PROD-007）。
 */
public final class ComboDtos {

	private ComboDtos() {
	}

	@Data
	@Schema(description = "组合保存入参")
	public static class ComboSaveCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "组合ID，空为新建", example = "1")
		private Long id;

		@Schema(description = "组合编号，空则自动生成", example = "CB20261221001")
		private String comboNo;

		@NotNull(message = "礼盒组合SKU不能为空")
		@Schema(description = "礼盒组合SKU ID", example = "201", requiredMode = Schema.RequiredMode.REQUIRED)
		private Long comboSkuId;

		@NotBlank(message = "组合名称不能为空")
		@Schema(description = "组合名称", example = "新春果礼", requiredMode = Schema.RequiredMode.REQUIRED)
		private String comboName;

		@NotBlank(message = "拆价规则不能为空")
		@Schema(description = "拆价规则：BY_PRICE-按价占比 BY_QTY-按数量占比 FIXED-固定额", example = "BY_PRICE",
				defaultValue = "BY_PRICE", requiredMode = Schema.RequiredMode.REQUIRED)
		private String splitRule;

		@Schema(description = "状态：0-停用 1-启用", example = "1", defaultValue = "1")
		private Integer status;

		@Schema(description = "备注", example = "节日礼盒")
		private String remark;

		@NotEmpty(message = "组合明细不能为空")
		@Valid
		@Schema(description = "组合明细")
		private List<ComboItemCmd> items;

	}

	@Data
	@Schema(description = "组合明细入参")
	public static class ComboItemCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@NotNull(message = "SKU不能为空")
		@Schema(description = "组合内SKU ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
		private Long skuId;

		@NotNull(message = "数量不能为空")
		@Schema(description = "数量", example = "2.000", requiredMode = Schema.RequiredMode.REQUIRED)
		private BigDecimal qty;

		@Schema(description = "固定拆价（FIXED 规则用）", example = "59.00")
		private BigDecimal fixedPrice;

	}

	@Data
	@Schema(description = "组合视图")
	public static class ComboVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "组合ID", example = "1")
		private Long id;

		@Schema(description = "组合编号", example = "CB20261221001")
		private String comboNo;

		@Schema(description = "礼盒组合SKU ID", example = "201")
		private Long comboSkuId;

		@Schema(description = "组合名称", example = "新春果礼")
		private String comboName;

		@Schema(description = "拆价规则", example = "BY_PRICE")
		private String splitRule;

		@Schema(description = "状态：0-停用 1-启用", example = "1")
		private Integer status;

		@Schema(description = "备注", example = "节日礼盒")
		private String remark;

		@Schema(description = "组合明细")
		private List<ComboItemVO> items;

		@Schema(description = "创建时间")
		private LocalDateTime createTime;

	}

	@Data
	@Schema(description = "组合明细视图")
	public static class ComboItemVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "组合内SKU ID", example = "1")
		private Long skuId;

		@Schema(description = "数量", example = "2.000")
		private BigDecimal qty;

		@Schema(description = "固定拆价（FIXED 规则用）", example = "59.00")
		private BigDecimal fixedPrice;

	}

	@Data
	@Schema(description = "拆价结果")
	public static class ComboSplitVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "礼盒组合SKU ID", example = "201")
		private Long comboSkuId;

		@Schema(description = "礼盒总价", example = "199.00")
		private BigDecimal totalPrice;

		@Schema(description = "拆价规则", example = "BY_PRICE")
		private String splitRule;

		@Schema(description = "各明细拆价")
		private List<ComboSplitItemVO> items;

	}

	@Data
	@Schema(description = "拆价明细")
	public static class ComboSplitItemVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "SKU ID", example = "1")
		private Long skuId;

		@Schema(description = "数量", example = "2.000")
		private BigDecimal qty;

		@Schema(description = "拆价权重（按价=单价×数量、按量=数量）", example = "120.00")
		private BigDecimal weight;

		@Schema(description = "分摊金额", example = "99.50")
		private BigDecimal allocatedPrice;

	}

}