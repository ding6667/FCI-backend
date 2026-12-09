package com.fci.art.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * 促销活动视图。
 *
 * @author fci
 */
@Data
@Schema(description = "促销活动")
public class PromotionVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "活动ID", example = "1")
	private Long id;

	@Schema(description = "活动编号", example = "P20261210001")
	private String promoNo;

	@Schema(description = "活动名称", example = "车厘子满99减10")
	private String promoName;

	@Schema(description = "活动类型：1-满减 2-满折 3-第二件半价 4-会员日 5-临期专区", example = "1")
	private Byte promoType;

	@Schema(description = "规则明细JSON", example = "{\"满\":99,\"减\":10}")
	private String ruleJson;

	@Schema(description = "叠加互斥声明（BR-06）", example = "EXCLUSIVE")
	private String stackRule;

	@Schema(description = "适用范围：1-全场 2-分类 3-SKU 4-门店", example = "2")
	private Byte scopeType;

	@Schema(description = "范围明细ID列表JSON", example = "{\"categoryIds\":[12]}")
	private String scopeJson;

	@Schema(description = "活动开始")
	private Instant startTime;

	@Schema(description = "活动结束")
	private Instant endTime;

	@Schema(description = "预算补贴上限", example = "5000.00")
	private BigDecimal budgetAmount;

	@Schema(description = "已补贴金额（回写）", example = "120.00")
	private BigDecimal usedAmount;

	@Schema(description = "活动审批单", example = "5")
	private Long approvalId;

	@Schema(description = "状态：0-草稿 1-待开始 2-进行中 3-已结束 4-已终止", example = "2")
	private Byte status;

	@Schema(description = "创建时间")
	private Instant createTime;

}
