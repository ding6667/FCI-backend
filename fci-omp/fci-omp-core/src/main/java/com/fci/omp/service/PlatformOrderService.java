package com.fci.omp.service;

import java.util.List;
import java.util.Map;

/**
 * 第三方平台订单接入：拉单持久化、接单确认、状态回传与失败重试。
 */
public interface PlatformOrderService {

    Map<String, Object> pull(Long platformId);

    boolean accept(String platformOrderNo);

    boolean callback(String platformOrderNo, Integer status);

    int retryFailed();

    List<Map<String, Object>> list(Integer status);
}
