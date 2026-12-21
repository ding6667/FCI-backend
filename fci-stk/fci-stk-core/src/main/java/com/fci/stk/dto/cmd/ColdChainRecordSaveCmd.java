package com.fci.stk.dto.cmd;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 冷链温湿度采集记录入参（INV-009）。temp/humidity 阈值可空，空则按系统默认判定越限。
 */
@Data
@Schema(description = "冷链温湿度采集记录入参")
public class ColdChainRecordSaveCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "门店ID不能为空")
	@Schema(description = "门店ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
	private Long storeId;

	@Schema(description = "采集设备编号", example = "CC-DEV-01")
	private String deviceNo;

	@Schema(description = "库位/货架位置", example = "冷藏A区-1排")
	private String position;

	@Schema(description = "关联批次ID", example = "1")
	private Long batchId;

	@Schema(description = "关联SKU ID", example = "1")
	private Long skuId;

	@NotNull(message = "温度不能为空")
	@Schema(description = "温度（℃）", example = "3.50", requiredMode = Schema.RequiredMode.REQUIRED)
	private BigDecimal temperature;

	@Schema(description = "湿度（%RH）", example = "88.00")
	private BigDecimal humidity;

	@Schema(description = "温度下限阈值，空用默认(0)", example = "0.00")
	private BigDecimal tempMin;

	@Schema(description = "温度上限阈值，空用默认(8)", example = "8.00")
	private BigDecimal tempMax;

	@Schema(description = "湿度下限阈值，空用默认(80)", example = "80.00")
	private BigDecimal humidityMin;

	@Schema(description = "湿度上限阈值，空用默认(95)", example = "95.00")
	private BigDecimal humidityMax;

	@Schema(description = "采集时间，空则取当前时间", example = "2026-12-21 10:00:00")
	private LocalDateTime collectedAt;

	@Schema(description = "备注", example = "整点巡检")
	private String remark;

}