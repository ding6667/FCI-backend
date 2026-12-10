package com.fci.store.service;

import com.fci.common.api.PageResult;
import com.fci.store.dto.query.ReservationQuery;
import com.fci.store.dto.cmd.ReservationSaveCmd;
import com.fci.store.dto.vo.ReservationVO;
import com.fci.store.dto.cmd.ReservationVerifyCmd;

public interface ReservationService {

    Long create(ReservationSaveCmd cmd);

    void verify(Long id, ReservationVerifyCmd cmd);

    void cancel(Long id);

    PageResult<ReservationVO> page(ReservationQuery query);
}