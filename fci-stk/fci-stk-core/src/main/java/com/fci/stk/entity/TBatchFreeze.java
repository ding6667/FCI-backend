package com.fci.stk.entity;

import com.fci.common.entity.AuditEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 批次冻结记录（stk_batch_freeze，INV-007）。召回发起时对批次执行冻结，冻结状态可查。
 */
@Getter
@Setter
@Entity
@Table(name = "stk_batch_freeze")
public class TBatchFreeze extends AuditEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	private Long id;

	@Column(name = "recall_id")
	private Long recallId;

	@Column(name = "batch_id", nullable = false)
	private Long batchId;

	@Column(name = "batch_no", nullable = false, length = 18)
	private String batchNo;

	@Column(name = "freeze_status", nullable = false)
	private Integer freezeStatus;

	@Column(name = "reason", length = 255)
	private String reason;

	@Column(name = "operator_emp_id")
	private Long operatorEmpId;

	@Column(name = "freeze_time", nullable = false)
	private LocalDateTime freezeTime;

}