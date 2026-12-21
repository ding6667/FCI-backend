package com.fci.crm.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 会员储值余额出入参（REQ-MEMBER-005）。
 */
public final class BalanceDtos {

	private BalanceDtos() {
	}

	@Data
	@Schema(description = "储值充值入参")
	public static class RechargeCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@NotNull(message = "充值金额不能为空")
		@Schema(description = "充值本金（元）", example = "100.00", requiredMode = Schema.RequiredMode.REQUIRED)
		private BigDecimal amount;

		@Schema(description = "赠送金额（元，可为 0）", example = "10.00")
		private BigDecimal giftAmount;

		@NotBlank(message = "充值单号不能为空")
		@Schema(description = "充值单号（幂等键）", example = "RC20261221001", requiredMode = Schema.RequiredMode.REQUIRED)
		private String refNo;

		@Schema(description = "备注", example = "门店充值满100送10")
		private String remark;

		@Schema(description = "操作人员工ID（为空时取当前登录人）", example = "1")
		private Long operatorEmpId;

	}

	@Data
	@Schema(description = "储值余额支付入参")
	public static class BalancePayCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@NotNull(message = "支付金额不能为空")
		@DecimalMin(value = "0.01", message = "支付金额必须大于0")
		@Schema(description = "支付金额（元）", example = "20.00", requiredMode = Schema.RequiredMode.REQUIRED)
		private BigDecimal amount;

		@NotBlank(message = "支付单号不能为空")
		@Schema(description = "支付单号（幂等键，建议用订单号）", example = "O20261221001", requiredMode = Schema.RequiredMode.REQUIRED)
		private String refNo;

		@Schema(description = "备注", example = "收银台余额支付")
		private String remark;

		@Schema(description = "操作人员工ID（为空时取当前登录人）", example = "1")
		private Long operatorEmpId;

	}

	@Data
	@Schema(description = "储值余额退款回冲入参")
	public static class BalanceRefundCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@NotNull(message = "退款金额不能为空")
		@DecimalMin(value = "0.01", message = "退款金额必须大于0")
		@Schema(description = "退款回冲金额（元）", example = "20.00", requiredMode = Schema.RequiredMode.REQUIRED)
		private BigDecimal amount;

		@NotBlank(message = "退款单号不能为空")
		@Schema(description = "退款单号（幂等键，建议用退款单/订单号）", example = "RF20261221001", requiredMode = Schema.RequiredMode.REQUIRED)
		private String refNo;

		@Schema(description = "备注", example = "订单取消回冲余额")
		private String remark;

		@Schema(description = "操作人员工ID（为空时取当前登录人）", example = "1")
		private Long operatorEmpId;

	}

	@Data
	@Schema(description = "储值流水分页查询条件")
	public static class BalanceRecordQuery implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "当前页码", example = "1", defaultValue = "1")
		private long current = 1;

		@Schema(description = "每页条数", example = "10", defaultValue = "10")
		private long size = 10;

		@Schema(description = "变动类型：1-充值 2-消费 3-退款 4-赠送（空=全部）", example = "1")
		private Integer changeType;

	}

	@Data
	@Schema(description = "储值账户视图")
	public static class BalanceVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "会员ID", example = "1")
		private Long memberId;

		@Schema(description = "储值余额（元）", example = "120.00")
		private BigDecimal balance;

		@Schema(description = "累计充值入账（本金+赠送，元）", example = "300.00")
		private BigDecimal totalRecharge;

		@Schema(description = "账户状态：0-冻结 1-正常", example = "1")
		private Integer status;

		@Schema(description = "乐观锁版本号", example = "3")
		private Integer version;

		@Schema(description = "最近更新时间", example = "2026-12-21 10:00:00")
		private LocalDateTime updateTime;

	}

	@Data
	@Schema(description = "储值流水视图")
	public static class BalanceRecordVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "流水ID", example = "1001")
		private Long id;

		@Schema(description = "会员ID", example = "1")
		private Long memberId;

		@Schema(description = "变动类型：1-充值 2-消费 3-退款 4-赠送", example = "1")
		private Integer changeType;

		@Schema(description = "变动金额（正数增加、负数减少）", example = "100.00")
		private BigDecimal amount;

		@Schema(description = "变动前余额", example = "20.00")
		private BigDecimal beforeBalance;

		@Schema(description = "变动后余额", example = "120.00")
		private BigDecimal afterBalance;

		@Schema(description = "关联单号", example = "RC20261221001")
		private String refNo;

		@Schema(description = "备注", example = "门店充值")
		private String remark;

		@Schema(description = "操作人员工ID", example = "1")
		private Long operatorEmpId;

		@Schema(description = "发生时间", example = "2026-12-21 10:00:00")
		private LocalDateTime createTime;

	}

}