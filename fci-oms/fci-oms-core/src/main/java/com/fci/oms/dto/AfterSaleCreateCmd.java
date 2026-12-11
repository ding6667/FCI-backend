package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 售后工单创建入参（UC-OMS-009）。
 *
 * @author fci
 */
@Data
@Schema(description = "售后工单创建入参")
public class AfterSaleCreateCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "订单ID不能为空")
	@Schema(description = "订单ID", example = "1")
	private Long orderId;

	@Schema(description = "订单明细行ID，整单售后为空", example = "1")
	private Long orderItemId;

	@NotNull(message = "工单类型不能为空")
	@Schema(description = "类型：1-退货退款 2-仅退款 3-坏果赔付 4-缺重退差 5-补发 6-补偿券 7-投诉", example = "3")
	private Integer type;

	@Schema(description = "发起渠道：1-线上申请 2-到店当面 3-客服外呼 4-评价自动转", example = "1")
	private Integer sourceChannel;

	@NotBlank(message = "顾客描述不能为空")
	@Schema(description = "顾客描述", example = "苹果有压伤")
	private String applyReason;

	@Schema(description = "问题占比，如0.3000表示三成坏果（BR-24）", example = "0.3000")
	private BigDecimal issueRatio;

	@Schema(description = "凭证图片/复秤记录 JSON", example = "{}")
	private String evidenceJson;

	@Schema(description = "顾客期望赔付额", example = "19.80")
	private BigDecimal expectAmount;

}
