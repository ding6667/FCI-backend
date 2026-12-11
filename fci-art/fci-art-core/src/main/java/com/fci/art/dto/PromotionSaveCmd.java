package com.fci.art.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * 促销活动保存入参（BR-04/06，UC-CRM-013 由本域承接活动台账）。
 *
 * @author fci
 */
@Data
@Schema(description = "促销活动保存入参")
public class PromotionSaveCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "活动ID，空为新建", example = "1")
	private Long id;

	@Schema(description = "活动编号，空则自动生成", example = "P20261210001")
	private String promoNo;

	@NotBlank(message = "活动名称不能为空")
	@Schema(description = "活动名称", example = "车厘子满99减10")
	private String promoName;

	@NotNull(message = "活动类型不能为空")
	@Schema(description = "活动类型：1-满减 2-满折 3-第二件半价 4-会员日 5-临期专区", example = "1")
	private Integer promoType;

	@NotBlank(message = "规则明细不能为空")
	@Schema(description = "规则明细JSON，如{\"满\":99,\"减\":10,\"scope\":[\"category:12\"]}",
			example = "{\"满\":99,\"减\":10}")
	private String ruleJson;

	@Schema(description = "叠加互斥声明（BR-06）：EXCLUSIVE 互斥 / WITH_COUPON 可叠券 / WITH_MEMBER 可叠会员价",
			example = "EXCLUSIVE")
	private String stackRule;

	@Schema(description = "适用范围：1-全场 2-分类 3-SKU 4-门店", example = "2", defaultValue = "1")
	private Integer scopeType;

	@Schema(description = "范围明细ID列表JSON", example = "{\"categoryIds\":[12]}")
	private String scopeJson;

	@NotNull(message = "活动开始时间不能为空")
	@Schema(description = "活动开始", example = "2026-12-10T00:00:00Z")
	private Instant startTime;

	@NotNull(message = "活动结束时间不能为空")
	@Schema(description = "活动结束", example = "2026-12-17T00:00:00Z")
	private Instant endTime;

	@Schema(description = "预算补贴上限", example = "5000.00")
	private BigDecimal budgetAmount;

	@Schema(description = "活动审批单（TODO(employee 审批中心)）", example = "5")
	private Long approvalId;

	@Schema(description = "状态：0-草稿 1-待开始 2-进行中 3-已结束 4-已终止", example = "0")
	private Integer status;

}
