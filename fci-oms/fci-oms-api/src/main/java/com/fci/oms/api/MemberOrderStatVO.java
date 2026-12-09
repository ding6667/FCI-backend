package com.fci.oms.api;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 会员消费统计（CRM RFM 标签计算，字段名与 fci-crm MemberOrderStatDTO 契约对齐）。
 *
 * @author fci
 */
@Data
@Schema(description = "会员消费统计")
public class MemberOrderStatVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "距最近一次消费天数（R）", example = "12")
	private Integer recencyDays;

	@Schema(description = "近 90 天消费频次（F）", example = "7")
	private Integer frequency;

	@Schema(description = "近 90 天消费金额（M）", example = "1280.50")
	private BigDecimal monetary;

}
