package com.fci.art.service;

import com.fci.art.dto.ComboDtos.ComboSaveCmd;
import com.fci.art.dto.ComboDtos.ComboSplitVO;
import com.fci.art.dto.ComboDtos.ComboVO;

import java.math.BigDecimal;
import java.util.List;

/**
 * 礼盒组合与拆价服务（PROD-007）。
 */
public interface ComboService {

	/** 新建或修改组合（整体替换明细），返回组合ID。 */
	Long save(ComboSaveCmd cmd);

	ComboVO getById(Long id);

	List<ComboVO> listByComboSku(Long comboSkuId);

	/**
	 * 按拆价规则把礼盒总价拆分到各明细。
	 * @param totalPrice 礼盒总价，空则取礼盒组合 SKU 标准售价
	 */
	ComboSplitVO splitPrice(Long id, BigDecimal totalPrice);

}