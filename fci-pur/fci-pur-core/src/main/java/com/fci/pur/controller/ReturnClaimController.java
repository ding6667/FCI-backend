package com.fci.pur.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.pur.dto.cmd.ReturnClaimCreateCmd;
import com.fci.pur.dto.vo.ReturnClaimVO;
import com.fci.pur.service.ReturnClaimService;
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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 退供索赔接口（SCM-007）：不合格批次退供单 + 扣款/索赔，确认后回写供应商评分。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/return-claims")
@Tag(name = "退供索赔")
public class ReturnClaimController {

	private final ReturnClaimService returnClaimService;

	@PostMapping
	@Operation(summary = "创建退供索赔单（幂等，状态 0-待确认）")
	@PreAuthorize("hasAuthority('pur:claim:manage')")
	public ApiResult<ReturnClaimVO> create(@Valid @RequestBody ReturnClaimCreateCmd cmd,
			@RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
		return ApiResult.ok(returnClaimService.create(cmd, idempotencyKey));
	}

	@GetMapping("/{returnNo}")
	@Operation(summary = "退供索赔单详情")
	@PreAuthorize("hasAuthority('pur:claim:view')")
	public ApiResult<ReturnClaimVO> getByNo(
			@Parameter(description = "退供单号", example = "RC202612210001") @PathVariable String returnNo) {
		return ApiResult.ok(returnClaimService.getByNo(returnNo));
	}

	@GetMapping
	@Operation(summary = "退供索赔单列表")
	@PreAuthorize("hasAuthority('pur:claim:view')")
	public ApiResult<PageResult<ReturnClaimVO>> list(
			@Parameter(description = "状态：0-待确认 1-已确认 2-已驳回") @RequestParam(required = false) Integer status,
			@RequestParam(required = false) Long supplierId,
			@RequestParam(required = false, defaultValue = "0") Integer page,
			@RequestParam(required = false, defaultValue = "20") Integer size) {
		return ApiResult.ok(returnClaimService.list(status == null ? null : status.byteValue(), supplierId, page, size));
	}

	@PostMapping("/{returnNo}:confirm")
	@Operation(summary = "确认退供（0-待确认 → 1-已确认，并扣减供应商合作评分）")
	@PreAuthorize("hasAuthority('pur:claim:manage')")
	public ApiResult<ReturnClaimVO> confirm(
			@Parameter(description = "退供单号", example = "RC202612210001") @PathVariable String returnNo) {
		return ApiResult.ok(returnClaimService.confirm(returnNo));
	}

}