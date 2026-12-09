package com.fci.oms.api;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 订单支付要素（FIN 支付前校验与回调，字段名与 fci-fin OrderPayInfoDTO 契约对齐）。
 *
 * @author fci
 */
@Data
@Schema(description = "订单支付要素")
public class OrderPayInfoVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "订单ID", example = "90001")
	private Long orderId;

	@Schema(description = "订单号", example = "P202612091030001234")
	private String orderNo;

	@Schema(description = "订单状态：0-待支付 1-已支付 2-待拣货 3-拣货中 4-配送中 5-待自提 6-已完成 7-已取消 8-售后中",
			example = "0")
	private Integer status;

	@Schema(description = "应收金额", example = "128.00")
	private BigDecimal receivableAmount;

	@Schema(description = "门店ID", example = "1001")
	private Long storeId;

	@Schema(description = "会员ID，散客为 0", example = "1")
	private Long memberId;

}
