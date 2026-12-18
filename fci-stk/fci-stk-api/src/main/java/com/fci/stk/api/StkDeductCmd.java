package com.fci.stk.api;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 库存扣减入参（订单支付成功后锁定结转已扣减）。
 *
 * @author fci
 */
@Data
@Schema(description = "库存扣减入参")
public class StkDeductCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "SKU ID", example = "1")
	private Long skuId;

	@Schema(description = "扣减量 kg", example = "10.000")
	private BigDecimal qty;

	@Schema(description = "订单ID（订单域，逻辑外键）", example = "1")
	private Long orderId;

	@NotNull(message = "订单号不能为空")
	@Schema(description = "订单号", example = "O20261201001")
	private String orderNo;

}