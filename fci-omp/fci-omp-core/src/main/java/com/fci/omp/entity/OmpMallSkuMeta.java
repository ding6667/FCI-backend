package com.fci.omp.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 顾客端商品展示元数据（角标/图标/卖点/问果卡片/当季与到仓标记）。
 */
@Data
@Entity
@Table(name = "omp_mall_sku_meta")
public class OmpMallSkuMeta implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "sku_id")
	private Long skuId;

	@Column(name = "en_name", length = 50)
	private String enName;

	@Column(name = "icon_key", length = 20)
	private String iconKey;

	@Column(name = "badge_text", length = 20)
	private String badgeText;

	@Column(name = "badge_type", length = 10)
	private String badgeType;

	@Column(name = "spec_text", length = 100)
	private String specText;

	@Column(name = "story", length = 255)
	private String story;

	@Column(name = "hero_desc", length = 255)
	private String heroDesc;

	@Column(name = "hero_stamp", length = 20)
	private String heroStamp;

	@Column(name = "vc_mg", precision = 6, scale = 1)
	private BigDecimal vcMg;

	@Column(name = "ai_tag", length = 20)
	private String aiTag;

	@Column(name = "ai_why", length = 100)
	private String aiWhy;

	@Column(name = "arrive_time", length = 10)
	private String arriveTime;

	@Column(name = "season_flag")
	private Integer seasonFlag;

	@Column(name = "fresh_flag")
	private Integer freshFlag;

	@Column(name = "update_time")
	private LocalDateTime updateTime;

}