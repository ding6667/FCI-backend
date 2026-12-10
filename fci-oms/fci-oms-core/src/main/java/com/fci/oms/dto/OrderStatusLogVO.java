package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;

/**
 * 订单状态流转日志 VO。
 *
 * @author fci
 */
@Data
@Schema(description = "订单状态流转日志")
public class OrderStatusLogVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "日志ID", example = "1")
	private Long id;

	@Schema(description = "订单ID", example = "1")
	private Long orderId;

	@Schema(description = "订单号冗余", example = "O20261201001")
	private String orderNo;

	@Schema(description = "原状态", example = "0")
	private Byte fromStatus;

	@Schema(description = "新状态", example = "1")
	private Byte toStatus;

	@Schema(description = "触发事件，如 PAY_SUCCESS / TIMEOUT_CLOSE", example = "PAY_SUCCESS")
	private String event;

	@Schema(description = "触发方：1-顾客 2-员工 3-系统任务 4-平台回调 5-骑手回传", example = "3")
	private Byte operatorType;

	@Schema(description = "触发方ID", example = "1")
	private Long operatorId;

	@Schema(description = "备注", example = "无")
	private String remark;

	@Schema(description = "发生时间", example = "2026-12-01 10:00:00")
	private Instant createTime;

}
