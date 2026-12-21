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
 * 供应商对账单（SCM-008）：按实收与索赔生成应付，携带账期与到期日。
 *
 * @author fci
 */
@Getter
@Setter
@Entity
@Table(name = "pur_supplier_statement")
public class TSupplierStatement extends AuditEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	private Long id;

	@Size(max = 32)
	@NotNull
	@Column(name = "statement_no", nullable = false, length = 32)
	private String statementNo;

	@NotNull
	@Column(name = "supplier_id", nullable = false)
	private Long supplierId;

	@NotNull
	@Column(name = "period_start", nullable = false)
	private LocalDate periodStart;

	@NotNull
	@Column(name = "period_end", nullable = false)
	private LocalDate periodEnd;

	@NotNull
	@ColumnDefault("0.00")
	@Column(name = "receipt_amount", nullable = false, precision = 12, scale = 2)
	private BigDecimal receiptAmount;

	@NotNull
	@ColumnDefault("0.00")
	@Column(name = "claim_amount", nullable = false, precision = 12, scale = 2)
	private BigDecimal claimAmount;

	@NotNull
	@ColumnDefault("0.00")
	@Column(name = "payable_amount", nullable = false, precision = 12, scale = 2)
	private BigDecimal payableAmount;

	@NotNull
	@ColumnDefault("0.00")
	@Column(name = "paid_amount", nullable = false, precision = 12, scale = 2)
	private BigDecimal paidAmount;

	@Column(name = "credit_days")
	private Integer creditDays;

	@Column(name = "due_date")
	private LocalDate dueDate;

	@NotNull
	@ColumnDefault("0")
	@Column(name = "status", nullable = false)
	private Byte status;

	@Size(max = 64)
	@Column(name = "idempotency_key", length = 64)
	private String idempotencyKey;

}