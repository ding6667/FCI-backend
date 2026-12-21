package com.fci.pur.entity;

import com.fci.common.entity.AuditEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.math.BigDecimal;

/**
 * 询价供应商报价与加权评分（SCM-002）。
 *
 * @author fci
 */
@Getter
@Setter
@Entity
@Table(name = "pur_inquiry_quote")
public class TInquiryQuote extends AuditEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	private Long id;

	@NotNull
	@Column(name = "inquiry_id", nullable = false)
	private Long inquiryId;

	@NotNull
	@Column(name = "supplier_id", nullable = false)
	private Long supplierId;

	@NotNull
	@Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
	private BigDecimal unitPrice;

	@NotNull
	@ColumnDefault("0")
	@Column(name = "credit_days", nullable = false)
	private Integer creditDays;

	@NotNull
	@ColumnDefault("0")
	@Column(name = "lead_time_days", nullable = false)
	private Integer leadTimeDays;

	@Column(name = "price_score", precision = 5, scale = 2)
	private BigDecimal priceScore;

	@Column(name = "credit_score", precision = 5, scale = 2)
	private BigDecimal creditScore;

	@Column(name = "lead_score", precision = 5, scale = 2)
	private BigDecimal leadScore;

	@Column(name = "score", precision = 5, scale = 2)
	private BigDecimal score;

	@NotNull
	@ColumnDefault("0")
	@Column(name = "selected", nullable = false)
	private Byte selected;

	@Size(max = 255)
	@Column(name = "remark")
	private String remark;

	@Size(max = 64)
	@Column(name = "idempotency_key", length = 64)
	private String idempotencyKey;

}