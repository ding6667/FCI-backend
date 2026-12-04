package com.fci.employee.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;
import org.hibernate.annotations.SQLRestriction;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 门店档案（t_store）。
 *
 * <p>
 * 员工域只读依赖：仅用于员工归属门店与门店名称展示，不写任何门店字段。
 * managerEmpId 为逻辑外键（避免与 t_employee.store_id 互指成环）。
 * </p>
 */
@Data
@Entity
@Table(name = "t_store")
@SQLRestriction("is_deleted = 0")
public class Store extends AuditEntity implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String storeCode;

	private String storeName;

	private String region;

	private String address;

	private BigDecimal longitude;

	private BigDecimal latitude;

	private String contactPhone;

	private Integer storeType;

	private BigDecimal areaM2;

	private String businessHours;

	private LocalDate openDate;

	private Long managerEmpId;

	private Integer supportsDelivery;

	private Integer supportsPickup;

	private Integer status;

}