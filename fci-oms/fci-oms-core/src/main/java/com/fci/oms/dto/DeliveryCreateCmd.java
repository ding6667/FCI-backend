package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 配送单创建入参（UC-OMS-007）。
 *
 * @author fci
 */
@Data
@Schema(description = "配送单创建入参")
public class DeliveryCreateCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "订单ID不能为空")
	@Schema(description = "订单ID", example = "1")
	private Long orderId;

	@Schema(description = "运力类型：1-自营骑手 2-第三方平台 3-顾客自提", example = "1")
	private Integer deliveryType;

	@Schema(description = "运力平台，自营运力为空", example = "0")
	private Long platformId;

	@Schema(description = "配送区域", example = "1")
	private Long areaId;

	@Schema(description = "承诺送达时间", example = "2026-12-01 11:00:00")
	private java.time.Instant promiseArriveTime;

	@Schema(description = "实际配送距离", example = "2.50")
	private BigDecimal distanceKm;

	@Schema(description = "运力成本", example = "5.00")
	private BigDecimal deliveryFee;

}
