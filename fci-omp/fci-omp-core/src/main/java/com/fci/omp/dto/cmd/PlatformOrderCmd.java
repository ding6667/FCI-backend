package com.fci.omp.dto.cmd;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 平台来单解析入参。
 */
@Data
@Schema(description = "平台来单解析入参")
public class PlatformOrderCmd {

	@NotNull
	@Schema(description = "平台ID", defaultValue = "1", example = "1")
	private Long platformId;

	@NotBlank
	@Schema(description = "平台侧商品/SKU标识", defaultValue = "MT-SKU-001", example = "MT-SKU-001")
	private String platformSkuId;

	@NotNull
	@Schema(description = "本地门店ID", defaultValue = "1", example = "1")
	private Long storeId;

	@Schema(description = "平台订单价", defaultValue = "0.00", example = "9.90")
	private BigDecimal platformPrice;
}