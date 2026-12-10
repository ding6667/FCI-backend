package com.fci.store.service;

import com.fci.common.api.PageResult;
import com.fci.store.dto.query.FoodSafetyLedgerQuery;
import com.fci.store.dto.cmd.FoodSafetyLedgerSaveCmd;
import com.fci.store.dto.vo.FoodSafetyLedgerVO;

/**
 * 食安台账录入与查询服务。
 */
public interface FoodSafetyLedgerService {

    Long create(FoodSafetyLedgerSaveCmd cmd);

    PageResult<FoodSafetyLedgerVO> page(FoodSafetyLedgerQuery query);
}