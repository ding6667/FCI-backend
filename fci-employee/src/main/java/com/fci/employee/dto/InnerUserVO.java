package com.fci.employee.dto;

import lombok.Data;

import java.util.List;

/**
 * 内部账号装载出参（design.md §5：empId/loginName/empName/storeId/pwdHash/status/roles/permissions）。
 *
 * <p>
 * 供 fci-auth 通过 Feign 装载身份并在 auth 侧完成口令校验，不对外暴露。
 * </p>
 */
@Data
public class InnerUserVO {

	private Long empId;

	private String loginName;

	private String empName;

	private Long storeId;

	private String pwdHash;

	private Integer status;

	private List<String> roles;

	private List<String> permissions;

}