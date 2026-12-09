package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 订单明细行 VO。
 *
 * @author fci
 */
@Data
@Schema(description = "订单明细行")
public class OrderItemVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "明细行ID")
	private Long id;

	@Schema(description = "行号")
	private Integer lineNo;

	@Schema(description = "SKU ID")
	private Long skuId;

	@Schema(description = "出库批次（散称锁批次后回填）")
	private Long batchId;

	@Schema(description = "成交时商品名快照")
	private String productNameSnap;

	@Schema(description = "成交时SKU编码快照")
	private String skuCodeSnap;

	@Schema(description = "成交时规格快照")
	private String specJsonSnap;

	@Schema(description = "计量方式快照：1-散称按重 2-计件")
	private Byte weighType;

	@Schema(description = "数量：散称为kg，计件为件数")
	private BigDecimal qty;

	@Schema(description = "预估净重（下单时）")
	private BigDecimal estNetWeight;

	@Schema(description = "实际净重（拣货复秤，BR-02/BR-19）")
	private BigDecimal netWeight;

	@Schema(description = "皮重")
	private BigDecimal tareWeight;

	@Schema(description = "成交单价（散称为元/500g）")
	private BigDecimal unitPrice;

	@Schema(description = "原价")
	private BigDecimal originPrice;

	@Schema(description = "优惠类型：0-无 1-会员价 2-活动价 3-券 4-满减 5-临期折价")
	private Byte discountType;

	@Schema(description = "行优惠")
	private BigDecimal discountAmount;

	@Schema(description = "行成交金额（DI-08）")
	private BigDecimal payAmount;

	@Schema(description = "行成本")
	private BigDecimal costAmount;

	@Schema(description = "已退数量")
	private BigDecimal returnQty;

	@Schema(description = "已退金额")
	private BigDecimal returnAmount;

	@Schema(description = "行状态：0-正常 1-缺货替换 2-已退 3-部分退 4-赔付")
	private Byte subStatus;

	@Schema(description = "等价替换后的SKU（BR-11）")
	private Long replaceSkuId;

}
