package com.fci.art.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * 价格方案保存入参（REQ-PROD-005/006，BR-04/05/06/14）。
 *
 * @author fci
 */
@Data
@Schema(description = "价格方案保存入参")
public class PricePlanSaveCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "方案ID，空为新建", example = "3")
	private Long id;

	@NotNull(message = "SKU ID不能为空")
	@Schema(description = "SKU ID", example = "1")
	private Long skuId;

	@Schema(description = "门店ID，0为全部门店", example = "0", defaultValue = "0")
	private Long storeId;

	@Schema(description = "批次ID，临期折价按批次生效（TODO(STK 库存域)校验）", example = "9")
	private Long batchId;

	@Schema(description = "关联促销活动ID", example = "1")
	private Long promoId;

	@NotNull(message = "价格类型不能为空")
	@Schema(description = "价格类型：1-门店标价 2-会员价 3-活动价 4-临期折价", example = "3")
	private Integer priceType;

	@NotNull(message = "到手价不能为空")
	@Schema(description = "到手价", example = "39.90")
	private BigDecimal price;

	@Schema(description = "折扣率，如0.7000表示七折（BR-05 阶梯档）", example = "0.7000")
	private BigDecimal discountRate;

	@NotNull(message = "生效开始时间不能为空")
	@Schema(description = "生效开始", example = "2026-12-10T00:00:00Z")
	private Instant effectStart;

	@NotNull(message = "生效结束时间不能为空")
	@Schema(description = "生效结束", example = "2026-12-17T00:00:00Z")
	private Instant effectEnd;

	@Schema(description = "是否可与券叠加（BR-06）", example = "0", defaultValue = "0")
	private Integer stackable;

	@Schema(description = "取用优先级，数值小者先", example = "1", defaultValue = "1")
	private Integer priority;

	@Schema(description = "改价审批单（TODO(employee 审批中心)提交后回填）", example = "8")
	private Long approvalId;

	@Schema(description = "维护人（默认取当前登录人）", example = "1")
	private Long operatorEmpId;

	@Schema(description = "状态：0-停用 1-生效 2-待生效 3-已过期", example = "1", defaultValue = "1")
	private Integer status;

}
