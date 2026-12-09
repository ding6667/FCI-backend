package com.fci.art.service;

import com.fci.art.api.PriceCalcResultVO;
import com.fci.art.dto.PricePlanSaveCmd;
import com.fci.art.dto.PricePlanVO;

import java.math.BigDecimal;
import java.util.List;

/**
 * 价格方案（REQ-PROD-005/006，BR-04/05/06/14 取价优先级）。
 *
 * @author fci
 */
public interface PricePlanService {

	Long save(PricePlanSaveCmd cmd);

	PricePlanVO getById(Long id);

	List<PricePlanVO> listBySku(Long skuId);

	void disable(Long id);

	PriceCalcResultVO calcPrice(Long skuId, Long storeId, BigDecimal qty, Long memberId);

}
