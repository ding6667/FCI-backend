package com.fci.art.api;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * SKU 完整详情（顾客端目录/购物车/订单装配用）。
 */
@Data
@Schema(description = "SKU 完整详情")
public class SkuDetailVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	private Long skuId;

	private String skuCode;

	private Long productId;

	@Schema(description = "SKU 名称（商品名）")
	private String skuName;

	private String productName;

	private String pinyinCode;

	private String origin;

	private String description;

	private Long categoryId;

	private String categoryName;

	private String specJson;

	private String saleUnit;

	@Schema(description = "计量方式：1-散称按重 2-计件")
	private Byte weighType;

	private BigDecimal price;

	private BigDecimal memberPrice;

	private Byte onlineFlag;

	@Schema(description = "SKU 状态：0-草稿 1-在库 2-销售中 3-已下架")
	private Byte status;

	private String grade;

	private Integer shelfLifeDays;

	private String tempZone;

	@Schema(description = "商品主图地址（取自 art_product.main_image_url，可为相对网关路径或完整 URL）")
	private String mainImageUrl;

}