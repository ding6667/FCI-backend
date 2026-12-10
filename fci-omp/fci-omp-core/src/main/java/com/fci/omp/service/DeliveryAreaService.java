package com.fci.omp.service;

import com.fci.common.api.PageResult;
import com.fci.omp.dto.query.DeliveryAreaQuery;
import com.fci.omp.dto.cmd.DeliveryAreaSaveCmd;
import com.fci.omp.dto.vo.DeliveryAreaVO;

public interface DeliveryAreaService {

    PageResult<DeliveryAreaVO> page(DeliveryAreaQuery query);

    DeliveryAreaVO get(Long id);

    DeliveryAreaVO checkCoverage(Long storeId, String areaCode);

    Long create(DeliveryAreaSaveCmd cmd);

    void update(Long id, DeliveryAreaSaveCmd cmd);

    void delete(Long id);
}