package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * 配送单 VO。
 *
 * @author fci
 */
@Data
@Schema(description = "配送单")
public class DeliveryVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "配送单ID", example = "1")
	private Long id;

	@Schema(description = "配送单号", example = "D20261201001")
	private String deliveryNo;

	@Schema(description = "订单ID", example = "1")
	private Long orderId;

	@Schema(description = "发货门店", example = "1")
	private Long storeId;

	@Schema(description = "运力平台", example = "0")
	private Long platformId;

	@Schema(description = "配送区域", example = "1")
	private Long areaId;

	@Schema(description = "运力类型：1-自营骑手 2-第三方平台 3-顾客自提", example = "1")
	private Byte deliveryType;

	@Schema(description = "骑手姓名", example = "王五")
	private String riderName;

	@Schema(description = "骑手电话（脱敏）", example = "138****0005")
	private String riderPhone;

	@Schema(description = "自营骑手员工ID", example = "1")
	private Long riderEmpId;

	@Schema(description = "包裹号（DF-20）", example = "DF20261201001")
	private String packageNo;

	@Schema(description = "实际配送距离", example = "2.50")
	private BigDecimal distanceKm;

	@Schema(description = "承诺送达时间", example = "2026-12-01 11:00:00")
	private Instant promiseArriveTime;

	@Schema(description = "派车时间", example = "2026-12-01 10:05:00")
	private Instant dispatchTime;

	@Schema(description = "骑手取货时间", example = "2026-12-01 10:10:00")
	private Instant pickupTime;

	@Schema(description = "送达时间", example = "2026-12-01 11:00:00")
	private Instant arriveTime;

	@Schema(description = "签收状态：0-未签收 1-已签收 2-拒收 3-超时未签", example = "0")
	private Byte signStatus;

	@Schema(description = "超时分钟数（BR-21 赔付依据）", example = "0")
	private Integer overtimeMinutes;

	@Schema(description = "运力成本", example = "5.00")
	private BigDecimal deliveryFee;

	@Schema(description = "异常原因", example = "")
	private String abnormalReason;

	@Schema(description = "状态：0-待派单 1-已派单 2-取货中 3-配送中 4-已送达 5-已完成 6-已取消", example = "1")
	private Byte status;

	@Schema(description = "创建时间", example = "2026-12-01 10:00:00")
	private Instant createTime;

}
