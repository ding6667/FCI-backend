package com.fci.pur.dto.cmd;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 验收定级明细行入参（BR-02 皮重、BR-08 定级扣重）。
 *
 * @author fci
 */
@Data
@Schema(description = "验收定级明细行入参")
public class ReceiptItemCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "SKU ID不能为空")
	@Schema(description = "SKU ID（商品域，校验存在/在售）", example = "1")
	private Long skuId;

	@Schema(description = "SKU 所属分类ID（可选，用于按品类分级标准校验实测定级）", example = "12")
	private Long categoryId;

	@NotBlank(message = "实测定级不能为空")
	@Schema(description = "实测定级：A/B/C/等外（BR-08）", example = "A")
	private String grade;

	@NotNull(message = "毛重不能为空")
	@Schema(description = "毛重 kg", example = "210.000")
	private BigDecimal grossWeight;

	@Schema(description = "皮重 kg（BR-02）", example = "10.000")
	private BigDecimal tareWeight;

	@Schema(description = "扣重 kg（水分/破损/超标）", example = "5.000")
	private BigDecimal deductionWeight;

	@Schema(description = "合格率，如 0.9200", example = "0.9200")
	private BigDecimal qualifiedRatio;

	@Schema(description = "实结单价（扣重后），空则沿用采购单价", example = "12.00")
	private BigDecimal unitPrice;

	@Schema(description = "拒收量 kg", example = "0.000")
	private BigDecimal rejectWeight;

	@Schema(description = "问题类型：腐烂/冻伤/规格不符/农残超标，无问题留空", example = "腐烂")
	private String issueType;

}