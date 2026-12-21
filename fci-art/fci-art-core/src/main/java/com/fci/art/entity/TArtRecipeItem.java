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
 * 果切加工配方原料明细（art_recipe_item，PROD-007）。
 */
@Getter
@Setter
@Entity
@Table(name = "art_recipe_item")
public class TArtRecipeItem extends AuditEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	private Long id;

	@Column(name = "recipe_id", nullable = false)
	private Long recipeId;

	@Column(name = "material_sku_id", nullable = false)
	private Long materialSkuId;

	@Column(name = "ratio", nullable = false, precision = 7, scale = 4)
	private BigDecimal ratio;

	@Column(name = "loss_rate", precision = 6, scale = 4)
	private BigDecimal lossRate;

	@Column(name = "remark", length = 255)
	private String remark;

}