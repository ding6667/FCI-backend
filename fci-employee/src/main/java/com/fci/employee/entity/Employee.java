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
 * 员工与账号（t_employee）。
 *
 * <p>
 * status：0-离职 1-在职 2-冻结；lastLoginTime 为 DEV-02 增量列，由 V1_1 迁移脚本追加。
 * </p>
 */
@Data
@TableName("t_employee")
public class Employee implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@TableId(value = "id", type = IdType.AUTO)
	private Long id;

	private String empNo;

	private String empName;

	private String phone;

	private Long storeId;

	private String loginName;

	private String pwdHash;

	private String jobTitle;

	private BigDecimal approvalLimit;

	private String healthCertNo;

	private LocalDate healthCertExpire;

	private LocalDate entryDate;

	private Integer status;

	private LocalDateTime lastLoginTime;

	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;

	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;

	@TableLogic
	@TableField(fill = FieldFill.INSERT)
	private Integer isDeleted;

}