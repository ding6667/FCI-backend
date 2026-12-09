package com.fci.oms.service;

import com.fci.oms.dto.CompensationCreateCmd;
import com.fci.oms.dto.CompensationVO;

/**
 * 赔付与补偿发放（REQ-ORDER-010、UC-OMS-010、BR-21/24/25）。
 *
 * @author fci
 */
public interface CompensationService {

	/**
	 * 创建赔付单：按原因码计算标准应赔额，超出标准且无审批 → OMS_010。
	 */
	String create(CompensationCreateCmd cmd);

	/**
	 * 执行发放：0-待发放→1-已发放，现金/券/积分发放走 TODO(FIN/CRM)。
	 */
	void issue(String compNo);

	CompensationVO getByCompNo(String compNo);

}
