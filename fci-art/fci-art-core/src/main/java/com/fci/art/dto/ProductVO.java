package com.fci.art.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;

/**
 * 商品（SPU）视图。
 *
 * @author fci
 */
@Data
@Schema(description = "商品（SPU）")
public class ProductVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "商品ID", example = "1")
	private Long id;

	@Schema(description = "分类ID", example = "12")
	private Long categoryId;

	@Schema(description = "分类名称", example = "浆果类")
	private String categoryName;

	@Schema(description = "品牌ID", example = "0")
	private Long brandId;

	@Schema(description = "品牌名称", example = "无品牌")
	private String brandName;

	@Schema(description = "商品编码", example = "PROD-BERRY-0001")
	private String productCode;

	@Schema(description = "商品名称", example = "智利车厘子")
	private String productName;

	@Schema(description = "拼音助记码", example = "zlclz")
	private String pinyinCode;

	@Schema(description = "产地", example = "智利")
	private String origin;

	@Schema(description = "储存条件", example = "0-4℃冷藏")
	private String storageCondition;

	@Schema(description = "默认等级", example = "A")
	private String defaultGrade;

	@Schema(description = "是否生鲜", example = "1")
	private Byte isFresh;

	@Schema(description = "标准保质期天数", example = "7")
	private Integer shelfLifeDays;

	@Schema(description = "食安必填项是否齐备（BR-09）", example = "1")
	private Byte foodCertFlag;

	@Schema(description = "商品描述", example = "JJ级 果径28-30mm")
	private String description;

	@Schema(description = "主图地址")
	private String mainImageUrl;

	@Schema(description = "状态：0-草稿 1-在库 2-销售中 3-已下架", example = "2")
	private Byte status;

	@Schema(description = "创建时间")
	private Instant createTime;

	@Schema(description = "更新时间")
	private Instant updateTime;

}
