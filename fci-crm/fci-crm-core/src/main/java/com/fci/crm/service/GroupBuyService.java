package com.fci.crm.service;

import java.util.List;
import java.util.Map;

/**
 * 社群团购：开团、参团、成团与团长佣金。
 */
public interface GroupBuyService {

    List<Map<String, Object>> list(Long storeId, Integer status);

    Long create(Map<String, Object> body);

    Map<String, Object> join(Long groupId, Map<String, Object> body);

    Map<String, Object> complete(Long groupId);

    List<Map<String, Object>> commissions(Long groupId);
}
