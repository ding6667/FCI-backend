package com.fci.art.entity;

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
 * 商品/价格关键字段变更追溯（art_change_log，PROD-008）。记录字段级前后值。
 */
@Getter
@Setter
@Entity
@Table(name = "art_change_log")
public class TArtChangeLog extends AuditEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	private Long id;

	@Column(name = "biz_type", nullable = false, length = 20)
	private String bizType;

	@Column(name = "biz_id", nullable = false)
	private Long bizId;

	@Column(name = "ref_sku_id")
	private Long refSkuId;

	@Column(name = "field_name", nullable = false, length = 50)
	private String fieldName;

	@Column(name = "before_value", length = 500)
	private String beforeValue;

	@Column(name = "after_value", length = 500)
	private String afterValue;

	@Column(name = "operator_emp_id")
	private Long operatorEmpId;

	@Column(name = "operator_type", length = 20)
	private String operatorType;

	@Column(name = "change_time", nullable = false)
	private LocalDateTime changeTime;

	@Column(name = "remark", length = 255)
	private String remark;

}