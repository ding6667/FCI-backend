package com.fci.art.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 商品（SPU）保存入参（REQ-PROD-001，四态状态机 0草稿 1在库 2销售中 3已下架）。
 *
 * @author fci
 */
@Data
@Schema(description = "商品保存入参")
public class ProductSaveCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "商品ID，空为新建", example = "1")
	private Long id;

	@NotNull(message = "分类ID不能为空")
	@Schema(description = "分类ID", example = "1")
	private Long categoryId;

	@Schema(description = "品牌ID，0为无品牌（散装农产品）", example = "0")
	private Long brandId;

	@NotBlank(message = "商品编码不能为空")
	@Schema(description = "商品编码（SKU 父级），全局唯一", example = "PROD-NEW-0001")
	private String productCode;

	@NotBlank(message = "商品名称不能为空")
	@Schema(description = "商品名称", example = "智利车厘子")
	private String productName;

	@Schema(description = "拼音助记码，收银检索用", example = "zlclz")
	private String pinyinCode;

	@Schema(description = "产地", example = "智利")
	private String origin;

	@Schema(description = "储存条件：常温/0-4℃冷藏/-18℃冷冻", example = "0-4℃冷藏")
	private String storageCondition;

	@Schema(description = "默认等级（枚举：A B C 等外）", example = "A")
	private String defaultGrade;

	@Schema(description = "是否生鲜（决定走批次效期管理）", example = "1", defaultValue = "1")
	private Integer isFresh;

	@Schema(description = "标准保质期天数，入库生成批次时的默认值", example = "7")
	private Integer shelfLifeDays;

	@Schema(description = "食安必填项是否齐备（BR-09）", example = "1")
	private Integer foodCertFlag;

	@Schema(description = "商品描述", example = "JJ级 果径28-30mm")
	private String description;

	@Schema(description = "主图地址", example = "https://cdn.example.com/cherry.png")
	private String mainImageUrl;

	@Schema(description = "状态：0-草稿 1-在库 2-销售中 3-已下架", example = "0")
	private Integer status;

}
