package com.fci.pur.dto.cmd;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * 供应商对账单生成入参（SCM-008）。
 */
@Data
@Schema(description = "供应商对账单生成入参")
public class SupplierStatementGenerateCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "供应商不能为空")
	@Schema(description = "供应商ID", example = "1")
	private Long supplierId;

	@NotNull(message = "对账期间起不能为空")
	@Schema(description = "对账期间起（含）", example = "2026-12-01")
	private LocalDate periodStart;

	@NotNull(message = "对账期间止不能为空")
	@Schema(description = "对账期间止（含）", example = "2026-12-31")
	private LocalDate periodEnd;

}