package com.fci.pur.dto.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 到货预约出参（SCM-004）。
 */
@Data
@Schema(description = "到货预约出参")
public class DeliveryAppointmentVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "预约单ID", example = "1")
	private Long id;

	@Schema(description = "预约单号", example = "DA202612200001")
	private String appointmentNo;

	@Schema(description = "关联采购单ID", example = "1")
	private Long poId;

	@Schema(description = "供应商ID", example = "1")
	private Long supplierId;

	@Schema(description = "到货门店ID", example = "1")
	private Long storeId;

	@Schema(description = "预约到店日期", example = "2026-12-20")
	private LocalDate arriveDate;

	@Schema(description = "到店时间窗", example = "05:00-07:00")
	private String timeWindow;

	@Schema(description = "卸货库位", example = "DOCK-01")
	private String locationCode;

	@Schema(description = "状态：0-待确认 1-已确认 2-已到店 3-已取消", example = "1")
	private Byte status;

	@Schema(description = "备注", example = "冷链车")
	private String remark;

	@Schema(description = "创建时间", example = "2026-12-20T10:00:00")
	private LocalDateTime createTime;

}