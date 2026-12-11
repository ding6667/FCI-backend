package com.fci.stk.controller;

import com.fci.common.api.ApiResult;
import com.fci.stk.dto.cmd.InventoryLockSaveCmd;
import com.fci.stk.dto.vo.InventoryLockVO;
import com.fci.stk.service.InventoryLockService;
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
 * 库存锁定接口（BR-11/BR-16）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/inventory-locks")
@Tag(name = "库存锁定")
public class InventoryLockController {

	private final InventoryLockService inventoryLockService;

	@PostMapping
	@PreAuthorize("hasAuthority('stk:inventory:manage')")
	@Operation(summary = "创建库存锁定（同步扣减批次可售量）")
	public ApiResult<Long> create(@Valid @RequestBody InventoryLockSaveCmd cmd) {
		return ApiResult.ok(inventoryLockService.create(cmd));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('stk:inventory:view')")
	@Operation(summary = "锁定记录详情")
	public ApiResult<InventoryLockVO> getById(
			@Parameter(description = "锁定记录ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(inventoryLockService.getById(id));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('stk:inventory:view')")
	@Operation(summary = "按门店与状态查询锁定记录")
	public ApiResult<List<InventoryLockVO>> list(
			@Parameter(description = "门店ID", example = "1") @RequestParam(required = false, defaultValue = "1")
			Long storeId,
			@Parameter(description = "状态：0-锁定中 1-已扣减 2-已释放 3-部分扣减", example = "0")
			@RequestParam(required = false, defaultValue = "0") Integer status) {
		return ApiResult.ok(inventoryLockService.listByStoreAndStatus(storeId, status == null ? null : status.byteValue()));
	}

	@GetMapping("/by-batch")
	@PreAuthorize("hasAuthority('stk:inventory:view')")
	@Operation(summary = "按批次查询锁定记录")
	public ApiResult<List<InventoryLockVO>> listByBatch(
			@Parameter(description = "批次ID", example = "1") @RequestParam(required = false, defaultValue = "1")
			Long batchId) {
		return ApiResult.ok(inventoryLockService.listByBatch(batchId));
	}

}