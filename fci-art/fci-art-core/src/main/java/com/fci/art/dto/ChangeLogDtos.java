package com.fci.art.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 档案变更追溯查询与视图（PROD-008）。
 */
public final class ChangeLogDtos {

	private ChangeLogDtos() {
	}

	@Data
	@Schema(description = "变更记录查询条件")
	public static class ChangeLogQuery implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "当前页码", example = "1", defaultValue = "1")
		private long current = 1;

		@Schema(description = "每页条数", example = "10", defaultValue = "10")
		private long size = 10;

		@Schema(description = "业务类型：PRODUCT/SKU/PRICE", example = "PRICE")
		private String bizType;

		@Schema(description = "业务单据ID", example = "3")
		private Long bizId;

		@Schema(description = "关联SKU ID（按SKU追溯价格/SKU变更）", example = "1")
		private Long refSkuId;

		@Schema(description = "操作人员工ID", example = "1")
		private Long operatorEmpId;

		@Schema(description = "变更时间起（含）", example = "2026-12-01 00:00:00")
		private LocalDateTime startTime;

		@Schema(description = "变更时间止（含）", example = "2026-12-31 23:59:59")
		private LocalDateTime endTime;

	}

	@Data
	@Schema(description = "变更记录视图")
	public static class ChangeLogVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "记录ID", example = "1")
		private Long id;

		@Schema(description = "业务类型：PRODUCT/SKU/PRICE", example = "PRICE")
		private String bizType;

		@Schema(description = "业务单据ID", example = "3")
		private Long bizId;

		@Schema(description = "关联SKU ID", example = "1")
		private Long refSkuId;

		@Schema(description = "变更字段", example = "price")
		private String fieldName;

		@Schema(description = "变更前值", example = "45.00")
		private String beforeValue;

		@Schema(description = "变更后值", example = "39.90")
		private String afterValue;

		@Schema(description = "操作人员工ID", example = "1")
		private Long operatorEmpId;

		@Schema(description = "操作人类型", example = "EMPLOYEE")
		private String operatorType;

		@Schema(description = "变更时间", example = "2026-12-21 10:00:00")
		private LocalDateTime changeTime;

		@Schema(description = "备注", example = "临期改价")
		private String remark;

	}

}