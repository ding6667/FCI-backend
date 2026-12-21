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
 * 供应商账期付款记录（SCM-008）。
 *
 * @author fci
 */
@Getter
@Setter
@Entity
@Table(name = "pur_supplier_payment")
public class TSupplierPayment extends AuditEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	private Long id;

	@Size(max = 32)
	@NotNull
	@Column(name = "payment_no", nullable = false, length = 32)
	private String paymentNo;

	@NotNull
	@Column(name = "statement_id", nullable = false)
	private Long statementId;

	@NotNull
	@Column(name = "supplier_id", nullable = false)
	private Long supplierId;

	@NotNull
	@Column(name = "amount", nullable = false, precision = 12, scale = 2)
	private BigDecimal amount;

	@NotNull
	@Column(name = "pay_date", nullable = false)
	private LocalDate payDate;

	@Size(max = 20)
	@Column(name = "pay_method", length = 20)
	private String payMethod;

	@NotNull
	@ColumnDefault("1")
	@Column(name = "status", nullable = false)
	private Byte status;

	@Size(max = 64)
	@Column(name = "idempotency_key", length = 64)
	private String idempotencyKey;

}