package com.fci.art.service;

import com.fci.art.dto.ShelfPositionSaveCmd;
import com.fci.art.dto.ShelfPositionVO;

import java.util.List;

/**
 * 陈列位（BR-11，UC-ART-005/UC-STK-003 拣货路径与上架协同）。
 *
 * @author fci
 */
public interface ShelfPositionService {

	Long save(ShelfPositionSaveCmd cmd);

	ShelfPositionVO getById(Long id);

	List<ShelfPositionVO> listByStore(Long storeId);

	void bindSku(Long id, Long skuId);

	void unbind(Long id);

	void disable(Long id);

}
