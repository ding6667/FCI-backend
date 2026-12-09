package com.fci.art.service;

import com.fci.art.dto.PromotionSaveCmd;
import com.fci.art.dto.PromotionVO;
import org.springframework.data.domain.Page;

/**
 * 促销活动（BR-04/06，UC-CRM-013 活动台账由本域承接）。
 *
 * @author fci
 */
public interface PromotionService {

	Long save(PromotionSaveCmd cmd);

	PromotionVO getById(Long id);

	Page<PromotionVO> list(Byte status, int page, int size);

	void start(Long id);

	void stop(Long id);

}
