package com.fci.pur.dto.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 询价报价与评分出参（SCM-002）。
 */
@Data
@Schema(description = "询价报价与评分出参")
public class InquiryQuoteVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "报价ID", example = "1")
	private Long id;

	@Schema(description = "询价单ID", example = "1")
	private Long inquiryId;

	@Schema(description = "供应商ID", example = "1")
	private Long supplierId;

	@Schema(description = "报价单价", example = "11.80")
	private BigDecimal unitPrice;

	@Schema(description = "账期天数", example = "15")
	private Integer creditDays;

	@Schema(description = "到货时效（天）", example = "2")
	private Integer leadTimeDays;

	@Schema(description = "价格得分", example = "98.31")
	private BigDecimal priceScore;

	@Schema(description = "账期得分", example = "100.00")
	private BigDecimal creditScore;

	@Schema(description = "时效得分", example = "100.00")
	private BigDecimal leadScore;

	@Schema(description = "综合加权得分", example = "98.99")
	private BigDecimal score;

	@Schema(description = "是否中标：0-否 1-是", example = "1")
	private Byte selected;

	@Schema(description = "备注", example = "含运费")
	private String remark;

}