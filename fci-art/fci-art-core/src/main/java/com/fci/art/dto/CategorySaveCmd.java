package com.fci.art.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 商品分类保存入参（REQ-PROD-002，自关联多级树）。
 *
 * @author fci
 */
@Data
@Schema(description = "商品分类保存入参")
public class CategorySaveCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "分类ID，空为新建", example = "12")
	private Long id;

	@NotNull(message = "父分类ID不能为空（0为顶级）")
	@Schema(description = "父分类ID，0为顶级", example = "1")
	private Long parentId;

	@NotBlank(message = "分类名称不能为空")
	@Schema(description = "分类名称", example = "浆果类")
	private String categoryName;

	@NotBlank(message = "分类编码不能为空")
	@Schema(description = "分类编码，参与 SKU 编码生成，全局唯一", example = "TROPICAL")
	private String categoryCode;

	@Schema(description = "临期预警阈值天数（BR-13）", example = "2", defaultValue = "3")
	private Integer nearExpiryDays;

	@Schema(description = "储存条件：常温/冷藏/冷冻/避光", example = "冷藏")
	private String storageType;

	@Schema(description = "排序", example = "1")
	private Integer sortOrder;

	@Schema(description = "状态：0-停用 1-启用", example = "1")
	private Integer status;

}
