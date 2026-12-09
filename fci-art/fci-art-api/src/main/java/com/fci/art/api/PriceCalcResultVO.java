package com.fci.art.api;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 商品计价结果（BR-04/05/06/14 优先级取价，供 fci-oms 下单计价消费）。
 *
 * @author fci
 */
@Data
@Schema(description = "商品计价结果")
public class PriceCalcResultVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "SKU ID", example = "1")
	private Long skuId;

	@Schema(description = "成交单价（元/计价单位）", example = "49.90")
	private BigDecimal unitPrice;

	@Schema(description = "原价（标价，用于展示优惠力度）", example = "59.90")
	private BigDecimal originPrice;

	@Schema(description = "优惠类型（DI-11）：0-无 1-会员价 2-活动价 3-券 4-满减 5-临期折价", example = "2")
	private Byte discountType;

	@Schema(description = "命中价格方案ID，未命中为空", example = "3")
	private Long pricePlanId;

	@Schema(description = "促销活动ID，未命中为空", example = "1")
	private Long promoId;

	@Schema(description = "是否可售（商品与 SKU 均销售中且线上/门店可见）", example = "true")
	private Boolean sellable;

}
