package com.fci.art.service;

import com.fci.art.dto.CategorySaveCmd;
import com.fci.art.dto.CategoryVO;

import java.util.List;

/**
 * 商品分类（REQ-PROD-002 制定商品分类目录，自关联多级 + 物化路径）。
 *
 * @author fci
 */
public interface CategoryService {

	Long save(CategorySaveCmd cmd);

	CategoryVO getById(Long id);

	List<CategoryVO> listChildren(Long parentId);

	List<CategoryVO> listByKeyword(String keyword);

	Integer nearExpiryDays(Long categoryId);

	void disable(Long id);

}
