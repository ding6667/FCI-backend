package com.fci.pur.dto.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 询价单出参（含报价与评分，SCM-002）。
 */
@Data
@Schema(description = "询价单出参")
public class InquiryVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "询价单ID", example = "1")
	private Long id;

	@Schema(description = "询价单号", example = "INQ202612200001")
	private String inquiryNo;

	@Schema(description = "门店ID", example = "1")
	private Long storeId;

	@Schema(description = "SKU ID", example = "1")
	private Long skuId;

	@Schema(description = "采购数量", example = "500.000")
	private BigDecimal purchaseQty;

	@Schema(description = "期望到货日期", example = "2026-12-20")
	private LocalDate expectArriveDate;

	@Schema(description = "状态：0-询价中 1-已定标 2-已取消", example = "1")
	private Byte status;

	@Schema(description = "定标供应商ID", example = "1")
	private Long selectedSupplierId;

	@Schema(description = "备注", example = "冬季猕猴桃询价")
	private String remark;

	@Schema(description = "报价与评分列表（按综合得分降序）", example = "[]")
	private List<InquiryQuoteVO> quotes;

	@Schema(description = "创建时间", example = "2026-12-20T10:00:00")
	private LocalDateTime createTime;

}