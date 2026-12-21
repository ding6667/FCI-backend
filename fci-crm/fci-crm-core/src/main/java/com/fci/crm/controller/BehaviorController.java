package com.fci.crm.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.crm.dto.BehaviorDtos.BehaviorConsentCmd;
import com.fci.crm.dto.BehaviorDtos.BehaviorConsentVO;
import com.fci.crm.dto.BehaviorDtos.BehaviorDatasetQuery;
import com.fci.crm.dto.BehaviorDtos.BehaviorDatasetVO;
import com.fci.crm.dto.BehaviorDtos.BehaviorEventQuery;
import com.fci.crm.dto.BehaviorDtos.BehaviorEventReportCmd;
import com.fci.crm.dto.BehaviorDtos.BehaviorEventVO;
import com.fci.crm.service.BehaviorEventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户行为采集接口（BEHAV-001 采集 / BEHAV-002 标准化 / BEHAV-004 供数 / BEHAV-005 合规授权）。
 */
@RestController
@RequestMapping("/behavior")
@RequiredArgsConstructor
@Tag(name = "会员经营-用户行为采集")
public class BehaviorController {

	private final BehaviorEventService behaviorEventService;

	@PostMapping("/events")
	@PreAuthorize("hasAuthority('behavior:collect')")
	@Operation(summary = "行为事件采集上报（按幂等键幂等）")
	public ApiResult<BehaviorEventVO> report(@Valid @RequestBody BehaviorEventReportCmd cmd) {
		return ApiResult.ok(behaviorEventService.report(cmd));
	}

	@GetMapping("/events")
	@PreAuthorize("hasAuthority('behavior:view')")
	@Operation(summary = "行为事件分页查询（类型/时间/会员/渠道筛选）")
	public ApiResult<PageResult<BehaviorEventVO>> pageEvents(BehaviorEventQuery query) {
		return ApiResult.ok(behaviorEventService.pageEvents(query));
	}

	@GetMapping("/dataset")
	@PreAuthorize("hasAuthority('behavior:view')")
	@Operation(summary = "BI 标准化数据集（分页或全量导出，仅标准化编码）")
	public ApiResult<BehaviorDatasetVO> dataset(BehaviorDatasetQuery query) {
		return ApiResult.ok(behaviorEventService.dataset(query));
	}

	@PostMapping("/consent")
	@PreAuthorize("hasAuthority('behavior:consent')")
	@Operation(summary = "行为授权/撤回（授权留痕、撤回触发匿名化，BEHAV-005）")
	public ApiResult<BehaviorConsentVO> consent(@Valid @RequestBody BehaviorConsentCmd cmd) {
		return ApiResult.ok(behaviorEventService.applyConsent(cmd));
	}

}