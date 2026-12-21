package com.fci.art.service;

import com.fci.art.dto.RecipeDtos.RecipeSaveCmd;
import com.fci.art.dto.RecipeDtos.RecipeVO;

import java.util.List;

/**
 * 果切加工配方服务（PROD-007）。
 */
public interface RecipeService {

	/** 新建或修改配方（整体替换明细），返回配方ID。 */
	Long save(RecipeSaveCmd cmd);

	RecipeVO getById(Long id);

	List<RecipeVO> listByOutputSku(Long outputSkuId);

	/** 停用配方。 */
	void disable(Long id);

}