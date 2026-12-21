package com.fci.pur.dto.cmd;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * 到货预约创建入参（SCM-004）。
 */
@Data
@Schema(description = "到货预约创建入参")
public class DeliveryAppointmentCreateCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "关联采购单ID，可空", example = "1")
	private Long poId;

	@NotNull(message = "供应商不能为空")
	@Schema(description = "供应商ID", example = "1")
	private Long supplierId;

	@NotNull(message = "到货门店不能为空")
	@Schema(description = "到货门店/仓ID", example = "1")
	private Long storeId;

	@NotNull(message = "预约到店日期不能为空")
	@Schema(description = "预约到店日期", example = "2026-12-20")
	private LocalDate arriveDate;

	@NotBlank(message = "到店时间窗不能为空")
	@Schema(description = "到店时间窗，如 05:00-07:00", example = "05:00-07:00")
	private String timeWindow;

	@Schema(description = "卸货库位/月台编码", example = "DOCK-01")
	private String locationCode;

	@Schema(description = "备注", example = "冷链车，需优先卸货")
	private String remark;

}