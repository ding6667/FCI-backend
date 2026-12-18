package com.fci.omp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 平台订单行映射解析结果，字段与 OMP 内部 {@code com.fci.omp.dto.vo.MappingResult} 对齐。
 */
@Data
@Schema(description = "平台订单映射解析结果")
public class MappingResult implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "映射ID", example = "1")
	private Long mappingId;

	@Schema(description = "平台ID", example = "1")
	private Long platformId;

	@Schema(description = "平台侧商品/SKU标识", example = "MT-SKU-001")
	private String platformSkuId;

	@Schema(description = "本地SKU ID", example = "1")
	private Long skuId;

	@Schema(description = "本地门店ID", example = "1")
	private Long storeId;

	@Schema(description = "平台标价", example = "9.90")
	private BigDecimal platformPrice;

	@Schema(description = "本地价", example = "9.90")
	private BigDecimal localPrice;

	@Schema(description = "价差金额", example = "0.00")
	private BigDecimal diffAmount;

	@Schema(description = "映射状态：1-已映射 2-挂起", example = "1")
	private Integer mappingStatus;
}