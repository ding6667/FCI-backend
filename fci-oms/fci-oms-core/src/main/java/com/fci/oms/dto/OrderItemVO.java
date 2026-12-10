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

	@Schema(description = "明细行ID", example = "1")
	private Long id;

	@Schema(description = "行号", example = "1")
	private Integer lineNo;

	@Schema(description = "SKU ID", example = "1")
	private Long skuId;

	@Schema(description = "出库批次（散称锁批次后回填）", example = "1")
	private Long batchId;

	@Schema(description = "成交时商品名快照", example = "红富士苹果")
	private String productNameSnap;

	@Schema(description = "成交时SKU编码快照", example = "FRUIT01001")
	private String skuCodeSnap;

	@Schema(description = "成交时规格快照", example = "{\"规格\":\"5斤装\"}")
	private String specJsonSnap;

	@Schema(description = "计量方式快照：1-散称按重 2-计件", example = "2")
	private Byte weighType;

	@Schema(description = "数量：散称为kg，计件为件数", example = "2.000")
	private BigDecimal qty;

	@Schema(description = "预估净重（下单时）", example = "2.000")
	private BigDecimal estNetWeight;

	@Schema(description = "实际净重（拣货复秤，BR-02/BR-19）", example = "2.000")
	private BigDecimal netWeight;

	@Schema(description = "皮重", example = "0.020")
	private BigDecimal tareWeight;

	@Schema(description = "成交单价（散称为元/500g）", example = "9.90")
	private BigDecimal unitPrice;

	@Schema(description = "原价", example = "12.90")
	private BigDecimal originPrice;

	@Schema(description = "优惠类型：0-无 1-会员价 2-活动价 3-券 4-满减 5-临期折价", example = "1")
	private Byte discountType;

	@Schema(description = "行优惠", example = "0.00")
	private BigDecimal discountAmount;

	@Schema(description = "行成交金额（DI-08）", example = "19.80")
	private BigDecimal payAmount;

	@Schema(description = "行成本", example = "12.00")
	private BigDecimal costAmount;

	@Schema(description = "已退数量", example = "0.000")
	private BigDecimal returnQty;

	@Schema(description = "已退金额", example = "0.00")
	private BigDecimal returnAmount;

	@Schema(description = "行状态：0-正常 1-缺货替换 2-已退 3-部分退 4-赔付", example = "0")
	private Byte subStatus;

	@Schema(description = "等价替换后的SKU（BR-11）", example = "0")
	private Long replaceSkuId;

}
