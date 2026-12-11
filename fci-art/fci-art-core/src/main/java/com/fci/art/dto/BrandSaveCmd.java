package com.fci.art.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 品牌保存入参（REQ-PROD-001 水果商品档案）。
 *
 * @author fci
 */
@Data
@Schema(description = "品牌保存入参")
public class BrandSaveCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "品牌ID，空为新建", example = "1")
	private Long id;

	@NotBlank(message = "品牌名称不能为空")
	@Schema(description = "品牌名称，全局唯一", example = "果切工坊")
	private String brandName;

	@Schema(description = "品牌Logo地址", example = "https://cdn.example.com/logo.png")
	private String logoUrl;

	@Schema(description = "主供货供应商ID（逻辑外键，TODO(PUR 供应商域)校验）", example = "1")
	private Long supplierId;

	@Schema(description = "是否自有品牌（果切/礼盒）", example = "1")
	private Integer isOwn;

	@Schema(description = "排序", example = "1")
	private Integer sortOrder;

	@Schema(description = "状态：0-停用 1-启用", example = "1")
	private Integer status;

}
