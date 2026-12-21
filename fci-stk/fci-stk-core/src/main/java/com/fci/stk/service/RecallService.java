package com.fci.stk.service;

import com.fci.stk.dto.cmd.RecallCreateCmd;
import com.fci.stk.dto.vo.RecallVO;

import java.util.List;

/**
 * 批次隔离与召回服务（INV-007）：发起召回时冻结批次并统计受影响订单，任务状态可推进。
 */
public interface RecallService {

	/** 创建召回任务：冻结批次、统计受影响订单，初始状态 0-待处理。 */
	RecallVO create(RecallCreateCmd cmd);

	RecallVO getByNo(String recallNo);

	List<RecallVO> list(Long storeId, Integer status);

	/** 推进召回状态（0→1→2，任意未终结可→3 关闭）。 */
	RecallVO advance(String recallNo, Integer targetStatus);

}