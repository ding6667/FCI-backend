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

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 冷链温湿度采集记录（stk_cold_chain_record，INV-009）。
 */
@Getter
@Setter
@Entity
@Table(name = "stk_cold_chain_record")
public class TColdChainRecord extends AuditEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	private Long id;

	@Column(name = "store_id", nullable = false)
	private Long storeId;

	@Column(name = "device_no", length = 50)
	private String deviceNo;

	@Column(name = "position", length = 100)
	private String position;

	@Column(name = "batch_id")
	private Long batchId;

	@Column(name = "sku_id")
	private Long skuId;

	@Column(name = "temperature", nullable = false, precision = 6, scale = 2)
	private BigDecimal temperature;

	@Column(name = "humidity", precision = 6, scale = 2)
	private BigDecimal humidity;

	@Column(name = "temp_min", precision = 6, scale = 2)
	private BigDecimal tempMin;

	@Column(name = "temp_max", precision = 6, scale = 2)
	private BigDecimal tempMax;

	@Column(name = "humidity_min", precision = 6, scale = 2)
	private BigDecimal humidityMin;

	@Column(name = "humidity_max", precision = 6, scale = 2)
	private BigDecimal humidityMax;

	@Column(name = "collected_at", nullable = false)
	private LocalDateTime collectedAt;

	@Column(name = "alert_flag", nullable = false)
	private Integer alertFlag;

	@Column(name = "alert_type", length = 100)
	private String alertType;

	@Column(name = "remark", length = 255)
	private String remark;

}