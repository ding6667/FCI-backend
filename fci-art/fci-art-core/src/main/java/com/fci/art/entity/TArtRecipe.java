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
 * 果切加工配方主表（art_recipe，PROD-007）。
 */
@Getter
@Setter
@Entity
@Table(name = "art_recipe")
public class TArtRecipe extends AuditEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	private Long id;

	@Column(name = "recipe_no", nullable = false, length = 32)
	private String recipeNo;

	@Column(name = "output_sku_id", nullable = false)
	private Long outputSkuId;

	@Column(name = "recipe_name", nullable = false, length = 100)
	private String recipeName;

	@Column(name = "loss_rate", precision = 6, scale = 4)
	private BigDecimal lossRate;

	@Column(name = "status", nullable = false)
	private Integer status;

	@Column(name = "remark", length = 255)
	private String remark;

}