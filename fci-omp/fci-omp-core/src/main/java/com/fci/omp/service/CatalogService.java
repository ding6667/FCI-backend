package com.fci.omp.service;

import com.fci.omp.dto.vo.CatalogItemVO;

import java.util.List;

public interface CatalogService {

    /**
     * 聚合 ART 可售 SKU 与本地渠道可售量，返回线上目录。
     */
    List<CatalogItemVO> listCatalog(Long storeId, Long categoryId, Integer pageNo, Integer pageSize);
}