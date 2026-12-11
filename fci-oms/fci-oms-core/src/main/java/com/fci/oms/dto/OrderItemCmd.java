package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 订单明细行入参（成交快照，BR-01 快照原则）。
 *
 * @author fci
 */
@Data
@Schema(description = "订单明细行入参")
public class OrderItemCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "SKU不能为空")
	@Schema(description = "SKU ID", example = "1")
	private Long skuId;

	@Schema(description = "成交时商品名快照", example = "红富士苹果")
	private String productNameSnap;

	@Schema(description = "成交时SKU编码快照", example = "FRUIT01001")
	private String skuCodeSnap;

	@Schema(description = "成交时规格快照 JSON", example = "{\"规格\":\"5斤装\"}")
	private String specJsonSnap;

	@NotNull(message = "计量方式不能为空")
	@Schema(description = "计量方式：1-散称按重 2-计件", example = "2")
	private Integer weighType;

	@NotNull(message = "数量不能为空")
	@Schema(description = "数量：散称为kg，计件为件数", example = "2.000")
	private BigDecimal qty;

	@Schema(description = "预估净重（下单时，散称）", example = "2.000")
	private BigDecimal estNetWeight;

	@NotNull(message = "成交单价不能为空")
	@Schema(description = "成交单价（散称为元/500g）", example = "9.90")
	private BigDecimal unitPrice;

	@Schema(description = "原价，用于展示优惠力度", example = "12.90")
	private BigDecimal originPrice;

	@Schema(description = "优惠类型：0-无 1-会员价 2-活动价 3-券 4-满减 5-临期折价", example = "1")
	private Integer discountType;

	@Schema(description = "行优惠金额", example = "0.00")
	private BigDecimal discountAmount;

	@NotNull(message = "行成交金额不能为空")
	@Schema(description = "行成交金额（DI-08）", example = "19.80")
	private BigDecimal payAmount;

	@Schema(description = "行成本，毛利分析用", example = "12.00")
	private BigDecimal costAmount;

}
