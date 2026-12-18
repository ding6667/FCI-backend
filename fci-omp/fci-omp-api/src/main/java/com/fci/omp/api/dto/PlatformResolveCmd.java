package com.fci.omp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 平台订单行映射解析入参，供 OMS 下单经 Feign 调用 OMP 解析本地映射与价差。
 */
@Data
@Schema(description = "平台订单行映射解析入参")
public class PlatformResolveCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "平台ID", example = "1")
	private Long platformId;

	@Schema(description = "平台侧商品/SKU标识", example = "MT-SKU-001")
	private String platformSkuId;

	@Schema(description = "本地门店ID", example = "1")
	private Long storeId;

	@Schema(description = "平台订单价", example = "9.90")
	private BigDecimal platformPrice;
}