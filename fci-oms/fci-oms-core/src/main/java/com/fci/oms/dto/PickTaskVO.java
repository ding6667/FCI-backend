package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * 拣货任务 VO。
 *
 * @author fci
 */
@Data
@Schema(description = "拣货任务")
public class PickTaskVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "任务ID", example = "1")
	private Long id;

	@Schema(description = "拣货任务号", example = "PT20261201001")
	private String taskNo;

	@Schema(description = "订单ID", example = "1")
	private Long orderId;

	@Schema(description = "门店ID", example = "1")
	private Long storeId;

	@Schema(description = "拣货员", example = "1")
	private Long pickerEmpId;

	@Schema(description = "复核员", example = "1")
	private Long checkerEmpId;

	@Schema(description = "波次号，多单合拣", example = "W20261201001")
	private String waveNo;

	@Schema(description = "按陈列位生成的拣货路径", example = "A1-A2-B1")
	private String pickRoute;

	@Schema(description = "是否缺货", example = "0")
	private Byte shortageFlag;

	@Schema(description = "缺货明细与替换方案", example = "{}")
	private String shortageJson;

	@Schema(description = "称重补差金额（BR-19）", example = "0.00")
	private BigDecimal reweighDiffAmount;

	@Schema(description = "超阈值需顾客确认", example = "0")
	private Byte needCustomerConfirm;

	@Schema(description = "开始拣货时间", example = "2026-12-01 10:05:00")
	private Instant startTime;

	@Schema(description = "完成/复核通过时间", example = "2026-12-01 11:00:00")
	private Instant finishTime;

	@Schema(description = "状态：0-待拣 1-拣货中 2-待顾客确认 3-已复核 4-缺货挂起", example = "1")
	private Byte status;

	@Schema(description = "创建时间", example = "2026-12-01 10:00:00")
	private Instant createTime;

}
