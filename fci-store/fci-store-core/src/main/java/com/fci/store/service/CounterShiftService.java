package com.fci.store.service;

import com.fci.common.api.PageResult;
import com.fci.store.dto.cmd.CashierShiftSaveCmd;
import com.fci.store.dto.vo.CashierShiftVO;
import com.fci.store.dto.query.CounterShiftQuery;
import com.fci.store.dto.cmd.CounterShiftSaveCmd;
import com.fci.store.dto.vo.CounterShiftVO;

/**
 * 收银台班次排班、换班与收银员排班明细的开班/离岗。
 */
public interface CounterShiftService {

    Long createShift(CounterShiftSaveCmd cmd);

    void changeShift(Long id, CounterShiftSaveCmd cmd);

    PageResult<CounterShiftVO> page(CounterShiftQuery query);

    Long openCashierShift(CashierShiftSaveCmd cmd);

    void closeCashierShift(Long id, CashierShiftSaveCmd cmd);

    PageResult<CashierShiftVO> cashierPage(CounterShiftQuery query);
}