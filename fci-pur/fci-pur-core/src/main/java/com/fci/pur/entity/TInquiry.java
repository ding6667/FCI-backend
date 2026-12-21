package com.fci.pur.entity;

import com.fci.common.entity.AuditEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 询价单（SCM-002）：单 SKU 询价，多家供应商报价后加权择优。
 *
 * @author fci
 */
@Getter
@Setter
@Entity
@Table(name = "pur_inquiry")
public class TInquiry extends AuditEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	private Long id;

	@Size(max = 32)
	@NotNull
	@Column(name = "inquiry_no", nullable = false, length = 32)
	private String inquiryNo;

	@NotNull
	@Column(name = "store_id", nullable = false)
	private Long storeId;

	@NotNull
	@Column(name = "sku_id", nullable = false)
	private Long skuId;

	@NotNull
	@Column(name = "purchase_qty", nullable = false, precision = 10, scale = 3)
	private BigDecimal purchaseQty;

	@Column(name = "expect_arrive_date")
	private LocalDate expectArriveDate;

	@NotNull
	@ColumnDefault("0")
	@Column(name = "status", nullable = false)
	private Byte status;

	@Column(name = "selected_supplier_id")
	private Long selectedSupplierId;

	@Size(max = 255)
	@Column(name = "remark")
	private String remark;

	@Size(max = 64)
	@Column(name = "idempotency_key", length = 64)
	private String idempotencyKey;

}