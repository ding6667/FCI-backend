package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 赔付/补偿发放入参（UC-OMS-010，BR-21/24/25）。
 *
 * @author fci
 */
@Data
@Schema(description = "赔付与补偿发放入参")
public class CompensationCreateCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "售后工单ID不能为空")
	@Schema(description = "售后工单ID", example = "1")
	private Long ticketId;

	@NotNull(message = "补偿方式不能为空")
	@Schema(description = "补偿方式：1-现金/原路退 2-发放优惠券 3-补发商品 4-赠送积分", example = "1")
	private Integer compType;

	@Schema(description = "现金补偿金额", example = "5.00")
	private BigDecimal compAmount;

	@Schema(description = "发放的券模板", example = "0")
	private Long couponId;

	@Schema(description = "补偿积分数", example = "0")
	private Integer points;

	@Schema(description = "原因码：TIMEOUT/BAD_FRUIT/SHORT_WEIGHT/DAMAGE", example = "BAD_FRUIT")
	private String reasonCode;

}
