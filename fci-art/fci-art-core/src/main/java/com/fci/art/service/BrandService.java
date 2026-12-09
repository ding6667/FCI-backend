package com.fci.art.service;

import com.fci.art.dto.BrandSaveCmd;
import com.fci.art.dto.BrandVO;

import java.util.List;

/**
 * 商品品牌（REQ-PROD-001 水果商品档案）。
 *
 * @author fci
 */
public interface BrandService {

	Long save(BrandSaveCmd cmd);

	BrandVO getById(Long id);

	List<BrandVO> list(String keyword, Byte status);

}
