package com.fci.pur.dto.cmd;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 询价供应商报价入参（SCM-002）。
 */
@Data
@Schema(description = "询价供应商报价入参")
public class InquiryQuoteCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "供应商不能为空")
	@Schema(description = "报价供应商ID", example = "1")
	private Long supplierId;

	@NotNull(message = "报价单价不能为空")
	@DecimalMin(value = "0.00", message = "报价单价不能为负")
	@Schema(description = "报价单价", example = "11.80")
	private BigDecimal unitPrice;

	@NotNull(message = "账期天数不能为空")
	@Min(value = 0, message = "账期天数不能为负")
	@Schema(description = "可给账期天数", example = "15")
	private Integer creditDays;

	@NotNull(message = "到货时效不能为空")
	@Min(value = 0, message = "到货时效不能为负")
	@Schema(description = "承诺到货时效（天）", example = "2")
	private Integer leadTimeDays;

	@Schema(description = "备注", example = "含运费")
	private String remark;

}