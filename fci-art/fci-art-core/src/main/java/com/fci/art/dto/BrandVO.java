package com.fci.art.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;

/**
 * 品牌视图。
 *
 * @author fci
 */
@Data
@Schema(description = "商品品牌")
public class BrandVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "品牌ID", example = "1")
	private Long id;

	@Schema(description = "品牌名称", example = "果切工坊")
	private String brandName;

	@Schema(description = "品牌Logo地址")
	private String logoUrl;

	@Schema(description = "主供货供应商ID")
	private Long supplierId;

	@Schema(description = "是否自有品牌", example = "1")
	private Byte isOwn;

	@Schema(description = "排序", example = "1")
	private Integer sortOrder;

	@Schema(description = "状态：0-停用 1-启用", example = "1")
	private Byte status;

	@Schema(description = "创建时间")
	private Instant createTime;

	@Schema(description = "更新时间")
	private Instant updateTime;

}
