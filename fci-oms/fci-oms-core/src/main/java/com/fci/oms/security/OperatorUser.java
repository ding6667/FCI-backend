package com.fci.oms.security;

import java.util.List;

/**
 * 网关透传的操作者身份快照。
 *
 * @param empId       员工ID
 * @param empName     员工姓名
 * @param storeId     所属门店ID（可空，总部操作）
 * @param permissions 权限码列表（ROLE_ 前缀之外的部分）
 * @author fci
 */
public record OperatorUser(Long empId, String empName, Long storeId, List<String> permissions) {
}
