package com.fci.employee.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 门店档案（t_store）。
 *
 * <p>
 * 员工域只读依赖：仅用于员工归属门店与门店名称展示，不写任何门店字段。
 * managerEmpId 为逻辑外键（避免与 t_employee.store_id 互指成环）。
 * </p>
 */
@Data
@TableName("t_store")
public class Store implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@TableId(value = "id", type = IdType.AUTO)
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

	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;

	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;

	@TableLogic
	@TableField(fill = FieldFill.INSERT)
	private Integer isDeleted;

}