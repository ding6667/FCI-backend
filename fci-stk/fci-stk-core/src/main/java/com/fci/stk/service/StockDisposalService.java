package com.fci.stk.service;

import java.util.Map;

/**
 * 临期/异常库存统一处置：折价、转制、停售、报损四类出口。
 */
public interface StockDisposalService {

    Map<String, Object> dispose(Map<String, Object> body);
}
