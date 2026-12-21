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

import java.math.BigDecimal;

/**
 * 礼盒组合明细与拆价（art_combo_item，PROD-007）。
 */
@Getter
@Setter
@Entity
@Table(name = "art_combo_item")
public class TArtComboItem extends AuditEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	private Long id;

	@Column(name = "combo_id", nullable = false)
	private Long comboId;

	@Column(name = "sku_id", nullable = false)
	private Long skuId;

	@Column(name = "qty", nullable = false, precision = 10, scale = 3)
	private BigDecimal qty;

	@Column(name = "fixed_price", precision = 10, scale = 2)
	private BigDecimal fixedPrice;

}