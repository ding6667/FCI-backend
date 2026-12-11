package com.fci.art.controller;

import com.fci.art.dto.ShelfPositionSaveCmd;
import com.fci.art.dto.ShelfPositionVO;
import com.fci.art.service.ShelfPositionService;
import com.fci.common.api.ApiResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 陈列位接口（BR-11）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/shelf-positions")
@Tag(name = "陈列位")
public class ShelfPositionController {

	private final ShelfPositionService shelfPositionService;

	@PostMapping
	@PreAuthorize("hasAuthority('art:shelf:manage')")
	@Operation(summary = "新建或修改陈列位（编码唯一）")
	public ApiResult<Long> save(@Valid @RequestBody ShelfPositionSaveCmd cmd) {
		return ApiResult.ok(shelfPositionService.save(cmd));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('art:shelf:view')")
	@Operation(summary = "陈列位详情")
	public ApiResult<ShelfPositionVO> getById(
			@Parameter(description = "陈列位ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(shelfPositionService.getById(id));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('art:shelf:view')")
	@Operation(summary = "按门店列陈列位")
	public ApiResult<List<ShelfPositionVO>> listByStore(
			@Parameter(description = "门店ID", example = "1") @RequestParam(required = false, defaultValue = "1") Long storeId) {
		return ApiResult.ok(shelfPositionService.listByStore(storeId));
	}

	@PostMapping("/{id}/bind")
	@PreAuthorize("hasAuthority('art:shelf:manage')")
	@Operation(summary = "绑定 SKU（→已绑定）")
	public ApiResult<Void> bind(@Parameter(description = "陈列位ID", example = "1") @PathVariable Long id,
			@Parameter(description = "SKU ID", example = "1")
			@RequestParam(required = false, defaultValue = "1") Long skuId) {
		shelfPositionService.bindSku(id, skuId);
		return ApiResult.ok();
	}

	@PostMapping("/{id}/unbind")
	@PreAuthorize("hasAuthority('art:shelf:manage')")
	@Operation(summary = "解绑 SKU（→空位）")
	public ApiResult<Void> unbind(@Parameter(description = "陈列位ID", example = "1") @PathVariable Long id) {
		shelfPositionService.unbind(id);
		return ApiResult.ok();
	}

	@PostMapping("/{id}/disable")
	@PreAuthorize("hasAuthority('art:shelf:manage')")
	@Operation(summary = "停用陈列位（须为空位）")
	public ApiResult<Void> disable(@Parameter(description = "陈列位ID", example = "1") @PathVariable Long id) {
		shelfPositionService.disable(id);
		return ApiResult.ok();
	}

}