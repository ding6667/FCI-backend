package com.fci.stk.controller;

import com.fci.common.api.ApiResult;
import com.fci.security.web.CurrentMemberResolver;
import com.fci.stk.dto.vo.BatchPassportVO;
import com.fci.stk.service.BatchPassportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 顾客端批次溯源接口（S1），网关 /api/stk/m/**。
 */
@RestController
@RequestMapping("/m")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('MALL_MEMBER')")
@Tag(name = "顾客端-批次溯源")
public class StkMallController {

	private final BatchPassportService batchPassportService;

	private final CurrentMemberResolver currentMember;

	@GetMapping("/batches/{batchNo}/passport")
	@Operation(summary = "S1 批次溯源护照（4 段时间线 + 4 格检测）")
	public ApiResult<BatchPassportVO> passport(@PathVariable String batchNo) {
		currentMember.requireId();
		return ApiResult.ok(batchPassportService.passport(batchNo));
	}

}