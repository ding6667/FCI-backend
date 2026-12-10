package com.fci.omp.dto.cmd;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 平台商品映射入参。
 */
@Data
@Schema(description = "平台商品映射入参")
public class MapSkuCmd {

	@NotNull
	@Schema(description = "平台ID", defaultValue = "1", example = "1")
	private Long platformId;

	@NotBlank
	@Schema(description = "平台侧商品/SKU标识", defaultValue = "MT-SKU-002", example = "MT-SKU-002")
	private String platformSkuId;

	@NotNull
	@Schema(description = "本地SKU ID", defaultValue = "1", example = "1")
	private Long skuId;
}