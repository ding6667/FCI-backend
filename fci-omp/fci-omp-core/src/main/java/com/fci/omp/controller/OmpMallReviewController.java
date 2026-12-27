package com.fci.omp.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.omp.dto.mall.MallDtos.MyReviewVO;
import com.fci.omp.dto.mall.MallDtos.ReviewCreateCmd;
import com.fci.omp.service.MallReviewService;
import com.fci.security.web.CurrentMemberResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 顾客端「我的评价」（O8/O9），网关 /api/omp/m/reviews。
 */
@RestController
@RequestMapping("/m/reviews")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('MALL_MEMBER')")
@Tag(name = "顾客端-我的评价")
public class OmpMallReviewController {

	private final MallReviewService reviewService;

	private final CurrentMemberResolver currentMember;

	@GetMapping
	@Operation(summary = "O8 我的评价列表")
	public ApiResult<PageResult<MyReviewVO>> list(@RequestParam(required = false, defaultValue = "1") int current,
			@RequestParam(required = false, defaultValue = "20") int size) {
		return ApiResult.ok(reviewService.list(currentMember.requireId(), current, size));
	}

	@PostMapping
	@Operation(summary = "O9 提交评价（仅已完成订单）")
	public ApiResult<Map<String, Long>> create(@RequestBody ReviewCreateCmd cmd) {
		Long id = reviewService.create(currentMember.requireId(), cmd);
		return ApiResult.ok(Map.of("id", id));
	}

}