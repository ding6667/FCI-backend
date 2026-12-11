package com.fci.stk.controller;

import com.fci.common.api.ApiResult;
import com.fci.stk.dto.cmd.InventoryLogCmd;
import com.fci.stk.dto.vo.InventoryLogVO;
import com.fci.stk.service.InventoryLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 库存变动流水接口（审计与BI数据源）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/inventory-logs")
@Tag(name = "库存变动流水")
public class InventoryLogController {

	private final InventoryLogService inventoryLogService;

	@PostMapping
	@PreAuthorize("hasAuthority('stk:inventory:manage')")
	@Operation(summary = "记录库存变动流水")
	public ApiResult<Long> create(@Valid @RequestBody InventoryLogCmd cmd) {
		return ApiResult.ok(inventoryLogService.create(cmd));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('stk:inventory:view')")
	@Operation(summary = "按门店与变动类型查询流水（按发生时间倒序）")
	public ApiResult<List<InventoryLogVO>> list(
			@Parameter(description = "门店ID", example = "1") @RequestParam(required = false, defaultValue = "1")
			Long storeId,
			@Parameter(description = "变动类型：1-采购入库 2-销售扣减 3-锁定 4-释放 5-调拨入 6-调拨出 7-报损", example = "1")
			@RequestParam(required = false, defaultValue = "1") Integer changeType) {
		return ApiResult.ok(inventoryLogService.listByStore(storeId, changeType == null ? null : changeType.byteValue()));
	}

	@GetMapping("/by-sku")
	@PreAuthorize("hasAuthority('stk:inventory:view')")
	@Operation(summary = "按SKU查询变动流水")
	public ApiResult<List<InventoryLogVO>> listBySku(
			@Parameter(description = "SKU ID", example = "1") @RequestParam(required = false, defaultValue = "1")
			Long skuId) {
		return ApiResult.ok(inventoryLogService.listBySku(skuId));
	}

}