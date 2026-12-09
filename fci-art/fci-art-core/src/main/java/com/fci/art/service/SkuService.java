package com.fci.art.service;

import com.fci.art.dto.SkuSaveCmd;
import com.fci.art.dto.SkuVO;

import java.util.List;

/**
 * 商品 SKU（REQ-PROD-001 档案、REQ-PROD-004 散称计量与皮重、REQ-PROD-005 售价与会员价）。
 *
 * @author fci
 */
public interface SkuService {

	Long save(SkuSaveCmd cmd);

	SkuVO getById(Long id);

	List<SkuVO> listByProduct(Long productId);

	boolean isSellable(Long skuId);

	void onShelf(Long id);

	void offShelf(Long id);

}
