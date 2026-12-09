package com.fci.art.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;

/**
 * 商品分类视图（REQ-PROD-002）。
 *
 * @author fci
 */
@Data
@Schema(description = "商品分类")
public class CategoryVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "分类ID", example = "12")
	private Long id;

	@Schema(description = "父分类ID，0为顶级", example = "1")
	private Long parentId;

	@Schema(description = "分类名称", example = "浆果类")
	private String categoryName;

	@Schema(description = "分类编码", example = "BERRY")
	private String categoryCode;

	@Schema(description = "层级，从1开始", example = "2")
	private Integer levelNo;

	@Schema(description = "物化路径", example = "/1/12/")
	private String path;

	@Schema(description = "临期预警阈值天数（BR-13）", example = "2")
	private Integer nearExpiryDays;

	@Schema(description = "储存条件", example = "冷藏")
	private String storageType;

	@Schema(description = "排序", example = "1")
	private Integer sortOrder;

	@Schema(description = "状态：0-停用 1-启用", example = "1")
	private Byte status;

	@Schema(description = "创建时间")
	private Instant createTime;

	@Schema(description = "更新时间")
	private Instant updateTime;

}
