package com.fci.crm.service;

import com.fci.common.api.PageResult;
import com.fci.crm.dto.MarketingDtos.CrowdBuildCmd;
import com.fci.crm.dto.MarketingDtos.CrowdBuildVO;
import com.fci.crm.dto.MarketingDtos.CrowdPreviewCmd;
import com.fci.crm.dto.MarketingDtos.OutreachStatsVO;
import com.fci.crm.dto.MarketingDtos.OutreachTaskCreateCmd;
import com.fci.crm.dto.MarketingDtos.OutreachTaskQuery;
import com.fci.crm.dto.MarketingDtos.OutreachTaskVO;
import com.fci.crm.dto.MarketingDtos.ReceiptReportCmd;
import com.fci.crm.dto.MarketingDtos.TagAssignCmd;
import com.fci.crm.dto.MarketingDtos.TagCreateCmd;
import com.fci.crm.dto.MarketingDtos.TagRefreshCmd;
import com.fci.crm.dto.MarketingDtos.TagRefreshVO;
import com.fci.crm.dto.MarketingDtos.TagVO;

/**
 * 标签与精准触达服务（REQ-MKT-005～007）。
 */
public interface MarketingService {

	TagVO createTag(TagCreateCmd cmd);

	PageResult<TagVO> pageTags(long current, long size, Integer status);

	int assignTags(TagAssignCmd cmd);

	long previewCrowd(CrowdPreviewCmd cmd);

	CrowdBuildVO buildCrowd(CrowdBuildCmd cmd);

	TagRefreshVO refreshTags(TagRefreshCmd cmd);

	OutreachTaskVO createTask(OutreachTaskCreateCmd cmd);

	OutreachTaskVO getTask(Long taskId);

	PageResult<OutreachTaskVO> pageTasks(OutreachTaskQuery query);

	OutreachTaskVO startTask(Long taskId);

	OutreachTaskVO finishTask(Long taskId);

	OutreachStatsVO taskStats(Long taskId);

	void reportReceipt(ReceiptReportCmd cmd);

	void reportVisit(Long taskId, Long memberId, Integer visitStatus, String visitResult);

}
