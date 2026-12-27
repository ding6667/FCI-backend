package com.fci.crm.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.crm.dto.MarketingDtos.CrowdBuildCmd;
import com.fci.crm.dto.MarketingDtos.CrowdBuildVO;
import com.fci.crm.dto.MarketingDtos.CrowdPreviewCmd;
import com.fci.crm.dto.MarketingDtos.OutreachStatsVO;
import com.fci.crm.dto.MarketingDtos.OutreachTaskCreateCmd;
import com.fci.crm.dto.MarketingDtos.OutreachTaskQuery;
import com.fci.crm.dto.MarketingDtos.OutreachTaskVO;
import com.fci.crm.dto.MarketingDtos.TagAssignCmd;
import com.fci.crm.dto.MarketingDtos.TagCreateCmd;
import com.fci.crm.dto.MarketingDtos.TagRefreshCmd;
import com.fci.crm.dto.MarketingDtos.TagRefreshVO;
import com.fci.crm.dto.MarketingDtos.TagVO;
import com.fci.crm.service.MarketingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 标签体系与精准触达接口（REQ-MKT-005～007）。
 */
@RestController
@RequestMapping
@RequiredArgsConstructor
@Tag(name = "会员经营-标签与触达")
public class MarketingController {

	private final MarketingService marketingService;

	@PostMapping("/tags")
	@PreAuthorize("hasAuthority('marketing:manage')")
	@Operation(summary = "创建标签")
	public ApiResult<TagVO> createTag(@Valid @RequestBody TagCreateCmd cmd) {
		return ApiResult.ok(marketingService.createTag(cmd));
	}

	@GetMapping("/tags")
	@PreAuthorize("hasAuthority('marketing:view')")
	@Operation(summary = "标签分页")
	public ApiResult<PageResult<TagVO>> pageTags(
			@Parameter(description = "页码", example = "1") @RequestParam(required = false, defaultValue = "1") long current,
			@Parameter(description = "每页条数", example = "10") @RequestParam(required = false, defaultValue = "10") long size,
			@Parameter(description = "状态：0-停用 1-启用", example = "1") @RequestParam(required = false, defaultValue = "1") Integer status) {
		return ApiResult.ok(marketingService.pageTags(current, size, status));
	}

	@PostMapping("/tags/assign")
	@PreAuthorize("hasAuthority('marketing:manage')")
	@Operation(summary = "会员打标签（当日快照 upsert）")
	public ApiResult<Integer> assign(@Valid @RequestBody TagAssignCmd cmd) {
		return ApiResult.ok(marketingService.assignTags(cmd));
	}

	@PostMapping("/crowd/preview")
	@PreAuthorize("hasAuthority('marketing:view')")
	@Operation(summary = "人群规模预览")
	public ApiResult<Long> preview(@RequestBody CrowdPreviewCmd cmd) {
		return ApiResult.ok(marketingService.previewCrowd(cmd));
	}

	@PostMapping("/marketing/crowds:build")
	@PreAuthorize("hasAuthority('marketing:view')")
	@Operation(summary = "人群圈选（等级/积分区间/标签/门店）")
	public ApiResult<CrowdBuildVO> buildCrowd(@Valid @RequestBody CrowdBuildCmd cmd) {
		return ApiResult.ok(marketingService.buildCrowd(cmd));
	}

	@PostMapping("/marketing/tags:refresh")
	@PreAuthorize("hasAuthority('marketing:manage')")
	@Operation(summary = "刷新会员 RFM 标签（单会员或全量）")
	public ApiResult<TagRefreshVO> refreshTags(@Valid @RequestBody TagRefreshCmd cmd) {
		return ApiResult.ok(marketingService.refreshTags(cmd));
	}

	@PostMapping("/outreach-tasks/{taskId}/visits/{memberId}")
	@PreAuthorize("hasAuthority('marketing:manage')")
	@Operation(summary = "记录会员回访结果（沉睡/流失召回闭环）")
	public ApiResult<Void> reportVisit(@PathVariable Long taskId, @PathVariable Long memberId,
			@RequestBody java.util.Map<String, Object> body) {
		Integer visitStatus = body.get("visitStatus") == null ? 1 : Integer.valueOf(String.valueOf(body.get("visitStatus")));
		marketingService.reportVisit(taskId, memberId, visitStatus,
				body.get("visitResult") == null ? null : String.valueOf(body.get("visitResult")));
		return ApiResult.ok();
	}

	@PostMapping("/outreach-tasks")
	@PreAuthorize("hasAuthority('marketing:manage')")
	@Operation(summary = "创建触达任务（预算校验 TODO 审批中心）")
	public ApiResult<OutreachTaskVO> createTask(@Valid @RequestBody OutreachTaskCreateCmd cmd) {
		return ApiResult.ok(marketingService.createTask(cmd));
	}

	@GetMapping("/outreach-tasks/{id}")
	@PreAuthorize("hasAuthority('marketing:view')")
	@Operation(summary = "触达任务详情")
	public ApiResult<OutreachTaskVO> taskDetail(
			@Parameter(description = "任务ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(marketingService.getTask(id));
	}

	@GetMapping("/outreach-tasks")
	@PreAuthorize("hasAuthority('marketing:view')")
	@Operation(summary = "触达任务分页")
	public ApiResult<PageResult<OutreachTaskVO>> pageTasks(OutreachTaskQuery query) {
		return ApiResult.ok(marketingService.pageTasks(query));
	}

	@PostMapping("/outreach-tasks/{id}/start")
	@PreAuthorize("hasAuthority('marketing:manage')")
	@Operation(summary = "启动任务（生成待发送回执）")
	public ApiResult<OutreachTaskVO> start(@Parameter(description = "任务ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(marketingService.startTask(id));
	}

	@PostMapping("/outreach-tasks/{id}/finish")
	@PreAuthorize("hasAuthority('marketing:manage')")
	@Operation(summary = "结束任务")
	public ApiResult<OutreachTaskVO> finish(@Parameter(description = "任务ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(marketingService.finishTask(id));
	}

	@GetMapping("/outreach-tasks/{id}/stats")
	@PreAuthorize("hasAuthority('marketing:view')")
	@Operation(summary = "任务效果统计（发送/到达/点击/转化）")
	public ApiResult<OutreachStatsVO> stats(@Parameter(description = "任务ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(marketingService.taskStats(id));
	}

}
