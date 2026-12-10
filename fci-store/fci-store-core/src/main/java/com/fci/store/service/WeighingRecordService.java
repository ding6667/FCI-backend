package com.fci.store.service;

import com.fci.common.api.PageResult;
import com.fci.store.dto.query.WeighingQuery;
import com.fci.store.dto.cmd.WeighingSaveCmd;
import com.fci.store.dto.vo.WeighingVO;

public interface WeighingRecordService {

    Long save(WeighingSaveCmd cmd);

    PageResult<WeighingVO> page(WeighingQuery query);
}