package com.fci.oms.api;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 订单摘要（STORE/OMP 称重计价与平台来单引用，字段名与 OrderBrief(orderId, orderAmount, status) 契约对齐）。
 *
 * @author fci
 */
@Data
@Schema(description = "订单摘要")
public class OrderBriefVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "订单ID", example = "90001")
	private Long orderId;

	@Schema(description = "订单金额（应收）", example = "128.00")
	private BigDecimal orderAmount;

	@Schema(description = "订单状态：0-待支付 1-已支付 2-待拣货 3-拣货中 4-配送中 5-待自提 6-已完成 7-已取消 8-售后中",
			example = "1")
	private Byte status;

}
