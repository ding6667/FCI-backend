package com.fci.art.controller;

import com.fci.art.dto.PromotionSaveCmd;
import com.fci.art.dto.PromotionVO;
import com.fci.art.service.PromotionService;
import com.fci.common.api.ApiResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 促销活动接口（BR-04/06）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/promotions")
@Tag(name = "促销活动")
public class PromotionController {

	private final PromotionService promotionService;

	@PostMapping
	@PreAuthorize("hasAuthority('art:promotion:manage')")
	@Operation(summary = "新建或修改促销活动（编号唯一）")
	public ApiResult<Long> save(@Valid @RequestBody PromotionSaveCmd cmd) {
		return ApiResult.ok(promotionService.save(cmd));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('art:promotion:view')")
	@Operation(summary = "活动详情")
	public ApiResult<PromotionVO> getById(@Parameter(description = "活动ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(promotionService.getById(id));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('art:promotion:view')")
	@Operation(summary = "活动分页列表")
	public ApiResult<Page<PromotionVO>> list(
			@Parameter(description = "状态：0-草稿 1-待开始 2-进行中 3-已结束 4-已终止", example = "2")
			@RequestParam(required = false, defaultValue = "2") Integer status,
			@Parameter(description = "页码，从0开始", example = "0") @RequestParam(required = false, defaultValue = "0") int page,
			@Parameter(description = "每页条数", example = "10") @RequestParam(required = false, defaultValue = "10") int size) {
		return ApiResult.ok(promotionService.list(status == null ? null : status.byteValue(), page, size));
	}

	@PostMapping("/{id}/start")
	@PreAuthorize("hasAuthority('art:promotion:manage')")
	@Operation(summary = "启动活动（草稿/待开始→进行中）")
	public ApiResult<Void> start(@Parameter(description = "活动ID", example = "1") @PathVariable Long id) {
		promotionService.start(id);
		return ApiResult.ok();
	}

	@PostMapping("/{id}/stop")
	@PreAuthorize("hasAuthority('art:promotion:manage')")
	@Operation(summary = "终止活动（进行中/待开始→已终止）")
	public ApiResult<Void> stop(@Parameter(description = "活动ID", example = "1") @PathVariable Long id) {
		promotionService.stop(id);
		return ApiResult.ok();
	}

}