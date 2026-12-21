package com.fci.crm.service;

import com.fci.common.api.PageResult;
import com.fci.crm.dto.BehaviorDtos.BehaviorConsentCmd;
import com.fci.crm.dto.BehaviorDtos.BehaviorConsentVO;
import com.fci.crm.dto.BehaviorDtos.BehaviorDatasetQuery;
import com.fci.crm.dto.BehaviorDtos.BehaviorDatasetVO;
import com.fci.crm.dto.BehaviorDtos.BehaviorEventQuery;
import com.fci.crm.dto.BehaviorDtos.BehaviorEventReportCmd;
import com.fci.crm.dto.BehaviorDtos.BehaviorEventVO;

/**
 * 用户行为采集服务（BEHAV-001 采集 / BEHAV-002 标准化 / BEHAV-004 供数 / BEHAV-005 合规）。
 */
public interface BehaviorEventService {

	/** 采集上报，按幂等键幂等。 */
	BehaviorEventVO report(BehaviorEventReportCmd cmd);

	/** 事件分页查询（类型/时间/会员/渠道筛选）。 */
	PageResult<BehaviorEventVO> pageEvents(BehaviorEventQuery query);

	/** BI 标准化数据集，支持分页或全量导出。 */
	BehaviorDatasetVO dataset(BehaviorDatasetQuery query);

	/** 授权/撤回；撤回触发历史事件匿名化并留痕。 */
	BehaviorConsentVO applyConsent(BehaviorConsentCmd cmd);

}