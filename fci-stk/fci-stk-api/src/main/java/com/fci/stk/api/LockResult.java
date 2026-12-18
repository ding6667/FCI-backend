package com.fci.stk.api;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 批次锁定结果（按剩余效期分摊后的逐批回执），跨域 Feign 契约 DTO。
 *
 * @author fci
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "批次锁定结果")
public class LockResult implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "锁定记录ID（stk_inventory_lock）", example = "1")
	private Long lockId;

	@Schema(description = "锁定流水号", example = "LK2026120100001")
	private String lockNo;

	@Schema(description = "批次ID", example = "1")
	private Long batchId;

	@Schema(description = "SKU ID", example = "1")
	private Long skuId;

	@Schema(description = "本批锁定量", example = "10.000")
	private BigDecimal lockQty;

	@Schema(description = "剩余效期天数", example = "3")
	private Integer remainingDays;

}