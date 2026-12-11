package com.fci.stk.controller;

import com.fci.common.api.ApiResult;
import com.fci.stk.dto.cmd.TransferOrderSaveCmd;
import com.fci.stk.dto.vo.TransferOrderVO;
import com.fci.stk.service.TransferOrderService;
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
 * 库存调拨单接口（单头+明细，BR-07/BR-10）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/transfer-orders")
@Tag(name = "库存调拨单")
public class TransferOrderController {

	private final TransferOrderService transferOrderService;

	@PostMapping
	@PreAuthorize("hasAuthority('stk:transfer:manage')")
	@Operation(summary = "创建调拨单（单头+按批次明细）")
	public ApiResult<Long> create(@Valid @RequestBody TransferOrderSaveCmd cmd) {
		return ApiResult.ok(transferOrderService.create(cmd));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('stk:transfer:view')")
	@Operation(summary = "调拨单详情（含明细）")
	public ApiResult<TransferOrderVO> getById(
			@Parameter(description = "调拨单ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(transferOrderService.getById(id));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('stk:transfer:view')")
	@Operation(summary = "按调出门店查询调拨单列表")
	public ApiResult<List<TransferOrderVO>> list(
			@Parameter(description = "调出门店ID", example = "1") @RequestParam(required = false, defaultValue = "1")
			Long fromStoreId) {
		return ApiResult.ok(transferOrderService.listByFromStore(fromStoreId));
	}

	@GetMapping("/by-status")
	@PreAuthorize("hasAuthority('stk:transfer:view')")
	@Operation(summary = "按状态查询调拨单列表")
	public ApiResult<List<TransferOrderVO>> listByStatus(
			@Parameter(description = "状态：0-草稿 1-审批中 2-待出库 3-在途 4-已入库 5-差异处理中 6-已关闭 7-已驳回", example = "1")
			@RequestParam(required = false, defaultValue = "1") Integer status) {
		return ApiResult.ok(transferOrderService.listByStatus(status == null ? null : status.byteValue()));
	}

}