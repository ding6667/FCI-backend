package com.fci.fin.dto.mall;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 顾客端支付/发票出入参（P1–P4）。
 */
public final class MallPayDtos {

	private MallPayDtos() {
	}

	@Data
	@Schema(description = "演示支付结果（P1）")
	public static class MockPayVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private String payNo;

		private String orderNo;

		private Integer payStatus;

		private String payStatusText;

		private Integer orderStatus;

		private String orderStatusText;

	}

	@Data
	@Schema(description = "支付单状态（P2）")
	public static class PayStatusVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private String payNo;

		private Long orderId;

		private Integer payStatus;

		private String payStatusText;

		private BigDecimal payAmount;

		private Integer payChannel;

		private String payChannelText;

	}

	@Data
	@Schema(description = "可开票订单（P3）")
	public static class InvoiceEligibleVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private String orderNo;

		private String storeName;

		private BigDecimal paidAmount;

		private String paidTimeText;

	}

	@Data
	@Schema(description = "顾客端开票申请（P4）")
	public static class MallInvoiceApplyCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private String orderNo;

		@Schema(description = "抬头类型：PERSONAL / COMPANY")
		private String titleType;

		private String title;

		private String taxNo;

		private String email;

	}

	@Data
	@Schema(description = "开票申请结果")
	public static class InvoiceApplyVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long id;

		private String invoiceNo;

		private Integer status;

		private String statusText;

	}

	@Data
	@Schema(description = "内部可开票订单列表返回容器占位")
	public static class InvoiceEligibleList implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private List<InvoiceEligibleVO> orders;

	}

}