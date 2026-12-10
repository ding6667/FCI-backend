package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * 赔付与补偿 VO。
 *
 * @author fci
 */
@Data
@Schema(description = "赔付与补偿")
public class CompensationVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "赔付单ID", example = "1")
	private Long id;

	@Schema(description = "赔付单号", example = "CP20261201001")
	private String compNo;

	@Schema(description = "售后工单ID", example = "1")
	private Long ticketId;

	@Schema(description = "订单ID", example = "1")
	private Long orderId;

	@Schema(description = "会员ID", example = "1")
	private Long memberId;

	@Schema(description = "补偿方式：1-现金/原路退 2-发放优惠券 3-补发商品 4-赠送积分", example = "1")
	private Byte compType;

	@Schema(description = "现金补偿金额", example = "5.00")
	private BigDecimal compAmount;

	@Schema(description = "发放的券模板", example = "0")
	private Long couponId;

	@Schema(description = "发放的会员券实例", example = "0")
	private Long memberCouponId;

	@Schema(description = "补偿积分数", example = "0")
	private Integer points;

	@Schema(description = "原因码：TIMEOUT/BAD_FRUIT/SHORT_WEIGHT/DAMAGE", example = "BAD_FRUIT")
	private String reasonCode;

	@Schema(description = "按 BR-21 标准算出的应赔额", example = "5.00")
	private BigDecimal standardAmount;

	@Schema(description = "与标准的偏离额（超标准须审批）", example = "0.00")
	private BigDecimal diffFromStandard;

	@Schema(description = "超标审批", example = "0")
	private Long approvalId;

	@Schema(description = "经办人", example = "1")
	private Long operatorEmpId;

	@Schema(description = "发放时间", example = "2026-12-01 11:00:00")
	private Instant occurTime;

	@Schema(description = "状态：0-待发放 1-已发放 2-发放失败 3-已撤回", example = "1")
	private Byte status;

}
