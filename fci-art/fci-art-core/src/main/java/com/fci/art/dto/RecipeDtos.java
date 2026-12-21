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
 * 果切加工配方出入参（PROD-007）。
 */
public final class RecipeDtos {

	private RecipeDtos() {
	}

	@Data
	@Schema(description = "配方保存入参")
	public static class RecipeSaveCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "配方ID，空为新建", example = "1")
		private Long id;

		@Schema(description = "配方编号，空则自动生成", example = "RC20261221001")
		private String recipeNo;

		@NotNull(message = "产出加工品SKU不能为空")
		@Schema(description = "产出加工品SKU ID", example = "101", requiredMode = Schema.RequiredMode.REQUIRED)
		private Long outputSkuId;

		@NotBlank(message = "配方名称不能为空")
		@Schema(description = "配方名称", example = "鲜果拼盘A", requiredMode = Schema.RequiredMode.REQUIRED)
		private String recipeName;

		@Schema(description = "整体损耗率（0~1）", example = "0.0800")
		private BigDecimal lossRate;

		@Schema(description = "状态：0-停用 1-启用", example = "1", defaultValue = "1")
		private Integer status;

		@Schema(description = "备注", example = "早市拼盘")
		private String remark;

		@NotEmpty(message = "配方原料不能为空")
		@Valid
		@Schema(description = "原料明细")
		private List<RecipeItemCmd> items;

	}

	@Data
	@Schema(description = "配方原料明细入参")
	public static class RecipeItemCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@NotNull(message = "原料SKU不能为空")
		@Schema(description = "原料SKU ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
		private Long materialSkuId;

		@NotNull(message = "原料占比不能为空")
		@Schema(description = "原料占比（0~1）", example = "0.5000", requiredMode = Schema.RequiredMode.REQUIRED)
		private BigDecimal ratio;

		@Schema(description = "该原料损耗率（0~1）", example = "0.0500")
		private BigDecimal lossRate;

		@Schema(description = "备注", example = "去核")
		private String remark;

	}

	@Data
	@Schema(description = "配方视图")
	public static class RecipeVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "配方ID", example = "1")
		private Long id;

		@Schema(description = "配方编号", example = "RC20261221001")
		private String recipeNo;

		@Schema(description = "产出加工品SKU ID", example = "101")
		private Long outputSkuId;

		@Schema(description = "配方名称", example = "鲜果拼盘A")
		private String recipeName;

		@Schema(description = "整体损耗率", example = "0.0800")
		private BigDecimal lossRate;

		@Schema(description = "状态：0-停用 1-启用", example = "1")
		private Integer status;

		@Schema(description = "备注", example = "早市拼盘")
		private String remark;

		@Schema(description = "原料明细")
		private List<RecipeItemVO> items;

		@Schema(description = "创建时间")
		private LocalDateTime createTime;

		@Schema(description = "更新时间")
		private LocalDateTime updateTime;

	}

	@Data
	@Schema(description = "配方原料明细视图")
	public static class RecipeItemVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "原料SKU ID", example = "1")
		private Long materialSkuId;

		@Schema(description = "原料占比（0~1）", example = "0.5000")
		private BigDecimal ratio;

		@Schema(description = "该原料损耗率（0~1）", example = "0.0500")
		private BigDecimal lossRate;

		@Schema(description = "备注", example = "去核")
		private String remark;

	}

}