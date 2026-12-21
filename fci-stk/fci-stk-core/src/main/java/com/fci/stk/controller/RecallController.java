package com.fci.stk.controller;

import com.fci.common.api.ApiResult;
import com.fci.stk.dto.cmd.RecallCreateCmd;
import com.fci.stk.dto.vo.RecallVO;
import com.fci.stk.service.RecallService;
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

import java.util.List;

/**
 * 批次隔离与召回接口（INV-007）。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/recalls")
@Tag(name = "批次召回")
public class RecallController {

	private final RecallService recallService;

	@PostMapping
	@PreAuthorize("hasAuthority('stk:batch:manage')")
	@Operation(summary = "创建召回任务（冻结批次、统计受影响订单）")
	public ApiResult<RecallVO> create(@Valid @RequestBody RecallCreateCmd cmd) {
		return ApiResult.ok(recallService.create(cmd));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('stk:batch:view')")
	@Operation(summary = "召回任务列表（门店/状态）")
	public ApiResult<List<RecallVO>> list(
			@Parameter(description = "门店ID", example = "1") @RequestParam(required = false) Long storeId,
			@Parameter(description = "状态：0-待处理 1-处理中 2-已完成 3-已关闭", example = "0")
			@RequestParam(required = false) Integer status) {
		return ApiResult.ok(recallService.list(storeId, status));
	}

	@GetMapping("/{recallNo}")
	@PreAuthorize("hasAuthority('stk:batch:view')")
	@Operation(summary = "召回任务详情")
	public ApiResult<RecallVO> getByNo(
			@Parameter(description = "召回任务单号", example = "RL20261221100001") @PathVariable String recallNo) {
		return ApiResult.ok(recallService.getByNo(recallNo));
	}

	@PostMapping("/{recallNo}/status")
	@PreAuthorize("hasAuthority('stk:batch:manage')")
	@Operation(summary = "推进召回状态（0→1→2，任意未终结可→3关闭）")
	public ApiResult<RecallVO> advance(
			@Parameter(description = "召回任务单号", example = "RL20261221100001") @PathVariable String recallNo,
			@Parameter(description = "目标状态：1-处理中 2-已完成 3-已关闭", example = "1")
			@RequestParam Integer status) {
		return ApiResult.ok(recallService.advance(recallNo, status));
	}

}