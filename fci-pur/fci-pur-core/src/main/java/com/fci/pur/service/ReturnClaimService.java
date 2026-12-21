package com.fci.pur.service;

import com.fci.common.api.PageResult;
import com.fci.pur.dto.cmd.ReturnClaimCreateCmd;
import com.fci.pur.dto.vo.ReturnClaimVO;

/**
 * 退供索赔服务（SCM-007）：不合格批次退供单 + 扣款/索赔金额，确认后回写供应商评分。
 *
 * @author fci
 */
public interface ReturnClaimService {

	/** 创建退供索赔单（按 idempotencyKey 幂等），状态 0-待确认。 */
	ReturnClaimVO create(ReturnClaimCreateCmd cmd, String idempotencyKey);

	/** 确认退供：0-待确认 → 1-已确认，并按合计金额扣减供应商合作评分。 */
	ReturnClaimVO confirm(String returnNo);

	ReturnClaimVO getByNo(String returnNo);

	PageResult<ReturnClaimVO> list(Byte status, Long supplierId, int page, int size);

}