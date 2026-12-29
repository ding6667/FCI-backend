package com.fci.art.service;

import com.fci.art.api.SkuInfoVO;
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

	/**
	 * 收银台在售目录：全部「销售中」商品下的销售中 SKU（含主图 mainImageUrl），按 SKU ID 升序分页。
	 */
	List<SkuVO> listOnSale(Integer pageNo, Integer pageSize);

	/**
	 * 按分类分页列 SKU（管理端全状态视图）。
	 */
	List<SkuVO> listByCategory(Long storeId, Long categoryId, Integer pageNo, Integer pageSize);

	/**
	 * 线上可售目录：按门店+分类过滤，仅销售中且线上可见（online_flag=1）的 SKU，分页返回。
	 */
	List<SkuInfoVO> listSellable(Long storeId, Long categoryId, Integer pageNo, Integer pageSize);

	boolean isSellable(Long skuId);

	void onShelf(Long id);

	void offShelf(Long id);

}
