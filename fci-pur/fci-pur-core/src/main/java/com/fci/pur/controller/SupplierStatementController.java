package com.fci.pur.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.pur.dto.cmd.SupplierPaymentCmd;
import com.fci.pur.dto.cmd.SupplierStatementGenerateCmd;
import com.fci.pur.dto.vo.SupplierStatementVO;
import com.fci.pur.service.SupplierStatementService;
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
 * 供应商对账接口（SCM-008）：按实收与索赔生成应付、账期付款记录。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/supplier-statements")
@Tag(name = "供应商对账")
public class SupplierStatementController {

	private final SupplierStatementService supplierStatementService;

	@PostMapping(":generate")
	@Operation(summary = "生成对账单（期间实收−索赔=应付，同周期幂等）")
	@PreAuthorize("hasAuthority('pur:statement:manage')")
	public ApiResult<SupplierStatementVO> generate(@Valid @RequestBody SupplierStatementGenerateCmd cmd,
			@RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
		return ApiResult.ok(supplierStatementService.generate(cmd, idempotencyKey));
	}

	@GetMapping("/{statementNo}")
	@Operation(summary = "对账单详情（含付款记录）")
	@PreAuthorize("hasAuthority('pur:statement:view')")
	public ApiResult<SupplierStatementVO> getByNo(
			@Parameter(description = "对账单号", example = "SS202612210001") @PathVariable String statementNo) {
		return ApiResult.ok(supplierStatementService.getByNo(statementNo));
	}

	@GetMapping
	@Operation(summary = "对账单列表")
	@PreAuthorize("hasAuthority('pur:statement:view')")
	public ApiResult<PageResult<SupplierStatementVO>> list(
			@RequestParam(required = false) Long supplierId,
			@Parameter(description = "状态：0-待付款 1-部分付款 2-已结清") @RequestParam(required = false) Integer status,
			@RequestParam(required = false, defaultValue = "0") Integer page,
			@RequestParam(required = false, defaultValue = "20") Integer size) {
		return ApiResult.ok(supplierStatementService.list(supplierId, status == null ? null : status.byteValue(), page,
				size));
	}

	@PostMapping("/{statementNo}:pay")
	@Operation(summary = "登记账期付款（回写已付与结清状态，幂等）")
	@PreAuthorize("hasAuthority('pur:statement:manage')")
	public ApiResult<SupplierStatementVO> pay(
			@Parameter(description = "对账单号", example = "SS202612210001") @PathVariable String statementNo,
			@Valid @RequestBody SupplierPaymentCmd cmd,
			@RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
		return ApiResult.ok(supplierStatementService.pay(statementNo, cmd, idempotencyKey));
	}

}