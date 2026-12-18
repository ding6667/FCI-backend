package com.fci.stk.api;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 库存锁定入参（订单下单前按效期分摊锁定，BR-03/BR-11）。
 *
 * @author fci
 */
@Data
@Schema(description = "库存锁定入参")
public class StkLockCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "SKU ID不能为空")
	@Schema(description = "SKU ID", example = "1")
	private Long skuId;

	@NotNull(message = "门店ID不能为空")
	@Schema(description = "门店ID", example = "1")
	private Long storeId;

	@NotNull(message = "锁定量不能为空")
	@Schema(description = "锁定量 kg", example = "10.000")
	private BigDecimal qty;

	@Schema(description = "订单ID（订单域，逻辑外键）", example = "1")
	private Long orderId;

	@NotNull(message = "订单号不能为空")
	@Schema(description = "订单号", example = "O20261201001")
	private String orderNo;

}