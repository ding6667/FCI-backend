package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 售后核定入参（UC-OMS-009/010，BR-24/25）。
 *
 * @author fci
 */
@Data
@Schema(description = "售后核定入参")
public class AssessCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "订单号，工单ID缺省时以此定位待核定工单", example = "P20261201001")
	private String orderNo;

	@Schema(description = "问题占比 0~1，缺重类由复秤差值自动算出", example = "0.3300")
	private BigDecimal issueRatio;

	@Schema(description = "凭证清单（图片、复秤流水号）")
	private List<String> evidence;

}