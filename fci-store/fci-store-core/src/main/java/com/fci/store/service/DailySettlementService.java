package com.fci.store.service;

import com.fci.common.api.PageResult;
import com.fci.store.dto.query.DailySettlementQuery;
import com.fci.store.dto.cmd.DailySettlementSaveCmd;
import com.fci.store.dto.vo.DailySettlementVO;
import com.fci.store.dto.cmd.SettlementReviewCmd;

public interface DailySettlementService {

    Long submit(DailySettlementSaveCmd cmd);

    void review(Long id, SettlementReviewCmd cmd);

    PageResult<DailySettlementVO> page(DailySettlementQuery query);
}