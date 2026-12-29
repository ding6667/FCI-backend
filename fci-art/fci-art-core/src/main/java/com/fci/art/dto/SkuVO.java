package com.fci.art.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * SKU 视图（档案 + 计量 + 价格）。
 *
 * @author fci
 */
@Data
@Schema(description = "商品SKU（规格·价格·计量）")
public class SkuVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "SKU ID", example = "1")
	private Long id;

	@Schema(description = "商品ID", example = "1")
	private Long productId;

	@Schema(description = "商品名称", example = "智利车厘子")
	private String productName;

	@Schema(description = "分类ID", example = "12")
	private Long categoryId;

	@Schema(description = "分类名称（取自商品所属分类）", example = "浆果类")
	private String categoryName;

	@Schema(description = "拼音/首字母检索码（取自商品档案，缺失时为空串）", example = "ZLCL")
	private String pinyinCode;

	@Schema(description = "SKU编码", example = "FRUITBERRY-JJ")
	private String skuCode;

	@Schema(description = "商品条码", example = "6901234567890")
	private String barcode;

	@Schema(description = "规格JSON", example = "{\"净重\":\"500g\"}")
	private String specJson;

	@Schema(description = "计量方式：1-散称按重 2-计件", example = "1")
	private Byte weighType;

	@Schema(description = "计价单位", example = "500g")
	private String saleUnit;

	@Schema(description = "单件皮重kg", example = "0.020")
	private BigDecimal tareWeight;

	@Schema(description = "整箱毛重kg", example = "5.500")
	private BigDecimal pkgWeight;

	@Schema(description = "等级", example = "A")
	private String grade;

	@Schema(description = "保质期天数", example = "7")
	private Integer shelfLifeDays;

	@Schema(description = "标准售价", example = "59.90")
	private BigDecimal price;

	@Schema(description = "最新成本价", example = "35.00")
	private BigDecimal costPrice;

	@Schema(description = "会员价", example = "49.90")
	private BigDecimal memberPrice;

	@Schema(description = "安全余量", example = "1.000")
	private BigDecimal safetyQty;

	@Schema(description = "库存预警阈值", example = "10")
	private Integer stockThreshold;

	@Schema(description = "线上最小购买量", example = "0.500")
	private BigDecimal minOrderQty;

	@Schema(description = "是否上架线上渠道", example = "1")
	private Byte onlineFlag;

	@Schema(description = "状态：0-草稿 1-在库 2-销售中 3-已下架", example = "2")
	private Byte status;

	@Schema(description = "商品主图URL（取自商品档案 art_product.main_image_url，无图时为 null）", example = "/api/omp/m/res/products/9001.jpg")
	private String mainImageUrl;

	@Schema(description = "是否可售（商品与SKU均销售中且渠道可见）", example = "true")
	private Boolean sellable;

	@Schema(description = "创建时间")
	private Instant createTime;

	@Schema(description = "更新时间")
	private Instant updateTime;

}
