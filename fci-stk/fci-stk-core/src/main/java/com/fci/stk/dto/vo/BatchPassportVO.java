package com.fci.stk.dto.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 顾客端批次溯源护照（S1）。
 */
@Data
@Schema(description = "批次溯源护照")
public class BatchPassportVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	private String batchNo;

	private Long skuId;

	private String skuName;

	private String iconKey;

	private String origin;

	private String grade;

	private String storeName;

	@Schema(description = "批次状态：0-在库 1-临期 2-折价中 3-停售 4-已清 5-已报损")
	private Integer status;

	private String statusText;

	private Integer remainingDays;

	private String producedDateText;

	private String expireDateText;

	private Boolean nearExpiry;

	private BigDecimal discountRate;

	private List<TimelineItemVO> timeline;

	private ChecksVO checks;

	@Data
	@Schema(description = "溯源时间线节点")
	public static class TimelineItemVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private String timeText;

		private String timeIso;

		private String title;

		private String desc;

	}

	@Data
	@Schema(description = "溯源检测格")
	public static class ChecksVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private String sugarDegreeText;

		private String pesticideResultText;

		private String coldChainText;

		private String supplierName;

	}

}