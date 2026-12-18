package com.fci.stk.api;

import java.io.Serial;
import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 库存释放入参（订单取消或支付超时，按订单整单释放）。
 *
 * @author fci
 */
@Data
@Schema(description = "库存释放入参")
public class StkReleaseCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "订单ID（订单域，逻辑外键）", example = "1")
	private Long orderId;

	@NotNull(message = "订单号不能为空")
	@Schema(description = "订单号", example = "O20261201001")
	private String orderNo;

	@NotNull(message = "释放原因不能为空")
	@Schema(description = "释放原因", example = "超时未支付")
	private String reason;

}