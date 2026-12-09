package com.fci.art.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * 价格方案视图。
 *
 * @author fci
 */
@Data
@Schema(description = "价格方案")
public class PricePlanVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "方案ID", example = "3")
	private Long id;

	@Schema(description = "SKU ID", example = "1")
	private Long skuId;

	@Schema(description = "SKU 名称", example = "智利车厘子 JJ级 500g")
	private String skuName;

	@Schema(description = "门店ID，0为全部门店", example = "0")
	private Long storeId;

	@Schema(description = "批次ID", example = "9")
	private Long batchId;

	@Schema(description = "促销活动ID", example = "1")
	private Long promoId;

	@Schema(description = "价格类型：1-门店标价 2-会员价 3-活动价 4-临期折价", example = "3")
	private Byte priceType;

	@Schema(description = "到手价", example = "39.90")
	private BigDecimal price;

	@Schema(description = "折扣率", example = "0.7000")
	private BigDecimal discountRate;

	@Schema(description = "生效开始")
	private Instant effectStart;

	@Schema(description = "生效结束")
	private Instant effectEnd;

	@Schema(description = "是否可与券叠加（BR-06）", example = "0")
	private Byte stackable;

	@Schema(description = "取用优先级", example = "1")
	private Integer priority;

	@Schema(description = "改价审批单", example = "8")
	private Long approvalId;

	@Schema(description = "维护人", example = "1")
	private Long operatorEmpId;

	@Schema(description = "状态：0-停用 1-生效 2-待生效 3-已过期", example = "1")
	private Byte status;

	@Schema(description = "创建时间")
	private Instant createTime;

}
