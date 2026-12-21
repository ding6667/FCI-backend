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

/**
 * 礼盒组合主表（art_combo，PROD-007）。splitRule 决定拆价算法。
 */
@Getter
@Setter
@Entity
@Table(name = "art_combo")
public class TArtCombo extends AuditEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	private Long id;

	@Column(name = "combo_no", nullable = false, length = 32)
	private String comboNo;

	@Column(name = "combo_sku_id", nullable = false)
	private Long comboSkuId;

	@Column(name = "combo_name", nullable = false, length = 100)
	private String comboName;

	@Column(name = "split_rule", nullable = false, length = 20)
	private String splitRule;

	@Column(name = "status", nullable = false)
	private Integer status;

	@Column(name = "remark", length = 255)
	private String remark;

}