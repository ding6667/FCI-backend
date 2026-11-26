package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 员工分页查询条件
 *
 * @author fci
 */
@Data
@Schema(description = "员工分页查询条件")
public class EmployeeQuery implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "当前页码")
	private long current = 1;

	@Schema(description = "每页条数")
	private long size = 10;

	@Schema(description = "员工编号（模糊）")
	private String empNo;

	@Schema(description = "姓名（模糊）")
	private String empName;

	@Schema(description = "手机号（模糊）")
	private String phone;

	@Schema(description = "所属门店ID")
	private Long storeId;

	@Schema(description = "状态：0-离职 1-在职 2-冻结")
	private Integer status;

	@Schema(description = "岗位（模糊）")
	private String jobTitle;

}