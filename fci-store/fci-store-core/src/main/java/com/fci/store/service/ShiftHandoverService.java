package com.fci.store.service;

import com.fci.common.api.PageResult;
import com.fci.store.dto.cmd.HandoverConfirmCmd;
import com.fci.store.dto.query.ShiftHandoverQuery;
import com.fci.store.dto.cmd.ShiftHandoverSaveCmd;
import com.fci.store.dto.vo.ShiftHandoverVO;

/**
 * 交接班登记与确认。
 */
public interface ShiftHandoverService {

    Long create(ShiftHandoverSaveCmd cmd);

    void confirm(HandoverConfirmCmd cmd);

    ShiftHandoverVO findById(Long id);

    PageResult<ShiftHandoverVO> page(ShiftHandoverQuery query);
}