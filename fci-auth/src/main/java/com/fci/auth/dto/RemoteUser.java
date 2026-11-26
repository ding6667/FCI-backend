package com.fci.auth.dto;

import java.util.List;

/**
 * {@code /inner/employee/load-user} 的返回载荷（feign 反序列化）。
 */
public record RemoteUser(Long empId, String loginName, String empName, Long storeId, String pwdHash,
                         Integer status, List<String> roles, List<String> permissions) {
}