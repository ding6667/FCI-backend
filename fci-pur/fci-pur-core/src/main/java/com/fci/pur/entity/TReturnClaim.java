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
 * 退供索赔单（SCM-007）：不合格批次退供，含扣款/索赔金额并回写供应商评分。
 *
 * @author fci
 */
@Getter
@Setter
@Entity
@Table(name = "pur_return_claim")
public class TReturnClaim extends AuditEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	private Long id;

	@Size(max = 32)
	@NotNull
	@Column(name = "return_no", nullable = false, length = 32)
	private String returnNo;

	@NotNull
	@Column(name = "supplier_id", nullable = false)
	private Long supplierId;

	@Column(name = "receipt_id")
	private Long receiptId;

	@Column(name = "po_id")
	private Long poId;

	@Column(name = "batch_id")
	private Long batchId;

	@NotNull
	@Column(name = "sku_id", nullable = false)
	private Long skuId;

	@NotNull
	@Column(name = "return_qty", nullable = false, precision = 10, scale = 3)
	private BigDecimal returnQty;

	@NotNull
	@ColumnDefault("0.00")
	@Column(name = "deduction_amount", nullable = false, precision = 10, scale = 2)
	private BigDecimal deductionAmount;

	@NotNull
	@ColumnDefault("0.00")
	@Column(name = "claim_amount", nullable = false, precision = 10, scale = 2)
	private BigDecimal claimAmount;

	@NotNull
	@ColumnDefault("0.00")
	@Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
	private BigDecimal totalAmount;

	@Size(max = 30)
	@Column(name = "issue_type", length = 30)
	private String issueType;

	@Size(max = 255)
	@Column(name = "reason")
	private String reason;

	@NotNull
	@ColumnDefault("0")
	@Column(name = "status", nullable = false)
	private Byte status;

	@Column(name = "score_delta", precision = 5, scale = 2)
	private BigDecimal scoreDelta;

	@Size(max = 64)
	@Column(name = "idempotency_key", length = 64)
	private String idempotencyKey;

}