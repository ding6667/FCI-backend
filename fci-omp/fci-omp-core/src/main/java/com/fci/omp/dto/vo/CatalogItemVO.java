package com.fci.omp.dto.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 线上目录项：ART 可售 SKU 摘要叠加本地渠道可售量。
 */
@Data
public class CatalogItemVO {

    @Schema(description = "SKU ID", example = "1001")
    private Long skuId;

    @Schema(description = "SKU 名称", example = "智利车厘子 JJ级 500g")
    private String skuName;

    @Schema(description = "标准售价（元/计价单位）", example = "59.90")
    private BigDecimal unitPrice;

    @Schema(description = "规格描述", example = "{\"净重\":\"500g\",\"等级\":\"JJ\"}")
    private String spec;

    @Schema(description = "状态：0-草稿 1-在库 2-销售中 3-已下架", example = "2")
    private Byte status;

    @Schema(description = "计量方式：1-散称按重 2-计件", example = "1")
    private Byte weighType;

    @Schema(description = "本地渠道可售量合计（分配-已锁），算不到置 0", example = "40.000")
    private BigDecimal sellableQty;
}