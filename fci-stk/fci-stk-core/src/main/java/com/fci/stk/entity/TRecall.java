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

/**
 * 批次召回任务（stk_recall，INV-007）。状态机 0待处理→1处理中→2已完成，任意未终结可→3已关闭。
 */
@Getter
@Setter
@Entity
@Table(name = "stk_recall")
public class TRecall extends AuditEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	private Long id;

	@Column(name = "recall_no", nullable = false, length = 32)
	private String recallNo;

	@Column(name = "batch_id", nullable = false)
	private Long batchId;

	@Column(name = "batch_no", nullable = false, length = 18)
	private String batchNo;

	@Column(name = "sku_id")
	private Long skuId;

	@Column(name = "store_id")
	private Long storeId;

	@Column(name = "reason", nullable = false, length = 255)
	private String reason;

	@Column(name = "status", nullable = false)
	private Integer status;

	@Column(name = "affected_order_count", nullable = false)
	private Integer affectedOrderCount;

	@Column(name = "operator_emp_id")
	private Long operatorEmpId;

	@Column(name = "remark", length = 255)
	private String remark;

}