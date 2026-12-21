package com.fci.stk.dto.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 冷链温湿度采集记录视图（INV-009）。
 */
@Data
@Schema(description = "冷链温湿度采集记录视图")
public class ColdChainRecordVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "记录ID", example = "1")
	private Long id;

	@Schema(description = "门店ID", example = "1")
	private Long storeId;

	@Schema(description = "采集设备编号", example = "CC-DEV-01")
	private String deviceNo;

	@Schema(description = "库位/货架位置", example = "冷藏A区-1排")
	private String position;

	@Schema(description = "关联批次ID", example = "1")
	private Long batchId;

	@Schema(description = "关联SKU ID", example = "1")
	private Long skuId;

	@Schema(description = "温度（℃）", example = "3.50")
	private BigDecimal temperature;

	@Schema(description = "湿度（%RH）", example = "88.00")
	private BigDecimal humidity;

	@Schema(description = "采集时间", example = "2026-12-21 10:00:00")
	private LocalDateTime collectedAt;

	@Schema(description = "是否越限：0-正常 1-越限", example = "0")
	private Integer alertFlag;

	@Schema(description = "越限类型", example = "TEMP_HIGH")
	private String alertType;

	@Schema(description = "备注", example = "整点巡检")
	private String remark;

}