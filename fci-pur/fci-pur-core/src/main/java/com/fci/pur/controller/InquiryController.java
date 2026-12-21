package com.fci.pur.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.pur.dto.cmd.InquiryCreateCmd;
import com.fci.pur.dto.cmd.InquiryQuoteCmd;
import com.fci.pur.dto.vo.InquiryVO;
import com.fci.pur.service.InquiryService;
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
 * 询价比价接口（SCM-002）：询价单 + 多供应商报价 + 加权评分定标。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/inquiries")
@Tag(name = "询价比价")
public class InquiryController {

	private final InquiryService inquiryService;

	@PostMapping
	@Operation(summary = "创建询价单（幂等）")
	@PreAuthorize("hasAuthority('pur:inquiry:manage')")
	public ApiResult<InquiryVO> create(@Valid @RequestBody InquiryCreateCmd cmd,
			@RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
		return ApiResult.ok(inquiryService.create(cmd, idempotencyKey));
	}

	@GetMapping("/{inquiryNo}")
	@Operation(summary = "询价单详情（含各供应商报价与评分）")
	@PreAuthorize("hasAuthority('pur:inquiry:view')")
	public ApiResult<InquiryVO> getByNo(
			@Parameter(description = "询价单号", example = "INQ202612210001") @PathVariable String inquiryNo) {
		return ApiResult.ok(inquiryService.getByNo(inquiryNo));
	}

	@GetMapping
	@Operation(summary = "询价单列表")
	@PreAuthorize("hasAuthority('pur:inquiry:view')")
	public ApiResult<PageResult<InquiryVO>> list(
			@Parameter(description = "状态：0-询价中 1-已定标 2-已取消") @RequestParam(required = false) Integer status,
			@RequestParam(required = false, defaultValue = "0") Integer page,
			@RequestParam(required = false, defaultValue = "20") Integer size) {
		return ApiResult.ok(inquiryService.list(status == null ? null : status.byteValue(), page, size));
	}

	@PostMapping("/{inquiryNo}/quotes")
	@Operation(summary = "登记供应商报价（同询价同供应商覆盖更新，幂等）")
	@PreAuthorize("hasAuthority('pur:inquiry:manage')")
	public ApiResult<InquiryVO> addQuote(
			@Parameter(description = "询价单号", example = "INQ202612210001") @PathVariable String inquiryNo,
			@Valid @RequestBody InquiryQuoteCmd cmd,
			@RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
		return ApiResult.ok(inquiryService.addQuote(inquiryNo, cmd, idempotencyKey));
	}

	@PostMapping("/{inquiryNo}:award")
	@Operation(summary = "定标：按价格/账期/时效加权评分择优，询价单转已定标")
	@PreAuthorize("hasAuthority('pur:inquiry:manage')")
	public ApiResult<InquiryVO> award(
			@Parameter(description = "询价单号", example = "INQ202612210001") @PathVariable String inquiryNo) {
		return ApiResult.ok(inquiryService.award(inquiryNo));
	}

}