package com.fci.art.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * SKU 保存入参（REQ-PROD-001 档案、REQ-PROD-004 散称计量与皮重、REQ-PROD-005 售价与会员价）。
 *
 * @author fci
 */
@Data
@Schema(description = "SKU 保存入参")
public class SkuSaveCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "SKU ID，空为新建", example = "1")
	private Long id;

	@NotNull(message = "商品ID不能为空")
	@Schema(description = "商品ID", example = "1")
	private Long productId;

	@Schema(description = "SKU编码（FRUIT+品类码+规格码），空则自动生成", example = "FRUITBERRY-JJ")
	private String skuCode;

	@Schema(description = "商品条码（店内自打码也落此字段），全局唯一", example = "6901234567890")
	private String barcode;

	@Schema(description = "规格JSON，如{\"净重\":\"500g\",\"包装\":\"盒装\"}", example = "{\"净重\":\"500g\"}")
	private String specJson;

	@Schema(description = "计量方式：1-散称按重 2-计件", example = "1", defaultValue = "1")
	private Integer weighType;

	@Schema(description = "计价单位：500g/个/盒/箱", example = "500g", defaultValue = "500g")
	private String saleUnit;

	@Schema(description = "单件皮重kg（BR-02 净重=毛重-皮重）", example = "0.020")
	private BigDecimal tareWeight;

	@Schema(description = "整箱毛重kg，采购换算用", example = "5.500")
	private BigDecimal pkgWeight;

	@Schema(description = "等级：A/B/C，定级上架的分级维度（BR-08）", example = "A")
	private String grade;

	@Schema(description = "本SKU保质期天数，覆盖商品默认值", example = "7")
	private Integer shelfLifeDays;

	@NotNull(message = "标准售价不能为空")
	@Schema(description = "标准售价（门店标价兜底）", example = "59.90")
	private BigDecimal price;

	@Schema(description = "最新成本价（BR-14 成本保护线基准）", example = "35.00")
	private BigDecimal costPrice;

	@Schema(description = "会员价，为空则按等级折扣实时计算", example = "49.90")
	private BigDecimal memberPrice;

	@Schema(description = "安全余量（BR-03 可用量扣减项）", example = "1.000")
	private BigDecimal safetyQty;

	@Schema(description = "库存预警阈值，低于触发补货建议", example = "10")
	private Integer stockThreshold;

	@Schema(description = "线上最小购买量", example = "0.500")
	private BigDecimal minOrderQty;

	@Schema(description = "是否上架线上渠道", example = "1", defaultValue = "1")
	private Integer onlineFlag;

	@Schema(description = "状态：0-草稿 1-在库 2-销售中 3-已下架", example = "0")
	private Integer status;

}
