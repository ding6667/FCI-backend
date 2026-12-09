package com.fci.art.service;

import com.fci.art.dto.ProductSaveCmd;
import com.fci.art.dto.ProductVO;
import org.springframework.data.domain.Page;

/**
 * 商品 SPU（REQ-PROD-001 档案、REQ-PROD-006/007 上架与下架，四态状态机）。
 *
 * @author fci
 */
public interface ProductService {

	Long save(ProductSaveCmd cmd);

	ProductVO getById(Long id);

	Page<ProductVO> list(Long categoryId, Byte status, String keyword, int page, int size);

	void onStock(Long id);

	void onShelf(Long id);

	void offShelf(Long id, String reason);

}
