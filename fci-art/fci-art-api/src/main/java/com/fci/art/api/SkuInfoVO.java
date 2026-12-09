package com.fci.art.api;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * SKU 摘要（供 fci-store/fci-omp 价差判定、fci-pur/fci-stk 批次校验消费）。
 *
 * <p>字段名与 STORE/OMP 契约 {@code SkuInfo(skuId, skuName, unitPrice, spec)} 对齐。</p>
 *
 * @author fci
 */
@Data
@Schema(description = "SKU 摘要")
public class SkuInfoVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "SKU ID", example = "1")
	private Long skuId;

	@Schema(description = "SKU 名称（商品名+规格）", example = "智利车厘子 JJ级 500g")
	private String skuName;

	@Schema(description = "标准售价（元/计价单位）", example = "59.90")
	private BigDecimal unitPrice;

	@Schema(description = "规格描述", example = "{\"净重\":\"500g\",\"等级\":\"JJ\"}")
	private String spec;

	@Schema(description = "状态：0-草稿 1-在库 2-销售中 3-已下架", example = "2")
	private Byte status;

	@Schema(description = "计量方式：1-散称按重 2-计件", example = "1")
	private Byte weighType;

	@Schema(description = "保质期天数", example = "7")
	private Integer shelfLifeDays;

	@Schema(description = "储存条件（温区）", example = "0-4℃冷藏")
	private String tempZone;

}
