package com.fci.employee.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 审批分页查询入参（design.md §2.2 C-SVC-APR@1）。
 *
 * @author fci
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ApprovalQuery extends PageQuery {

	private String bizType;

	private Integer approveResult;

	private Long approverEmpId;

	private Long applyEmpId;

	private String bizNo;

}