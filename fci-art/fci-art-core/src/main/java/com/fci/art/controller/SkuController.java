package com.fci.art.controller;

import com.fci.art.dto.SkuSaveCmd;
import com.fci.art.dto.SkuVO;
import com.fci.art.service.SkuService;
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
 * SKU 接口（REQ-PROD-001 档案、REQ-PROD-004 散称计量与皮重、REQ-PROD-005 售价与会员价）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/skus")
@Tag(name = "商品SKU")
public class SkuController {

	private final SkuService skuService;

	@PostMapping
	@PreAuthorize("hasAuthority('art:sku:manage')")
	@Operation(summary = "新建或修改SKU（编码/条码唯一，BR-14 成本保护线）")
	public ApiResult<Long> save(@Valid @RequestBody SkuSaveCmd cmd) {
		return ApiResult.ok(skuService.save(cmd));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('art:sku:view')")
	@Operation(summary = "SKU 详情（含可售判定）")
	public ApiResult<SkuVO> getById(@Parameter(description = "SKU ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(skuService.getById(id));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('art:sku:view')")
	@Operation(summary = "按商品列 SKU / 按分类分页（storeId+categoryId 对齐线上目录）")
	public ApiResult<List<SkuVO>> listByProduct(
			@Parameter(description = "商品ID", example = "1") @RequestParam(required = false) Long productId,
			@Parameter(description = "门店ID（门店上下文，可空）", example = "1") @RequestParam(required = false) Long storeId,
			@Parameter(description = "分类ID，空则按商品", example = "1") @RequestParam(required = false) Long categoryId,
			@Parameter(description = "页码，从1开始", example = "1") @RequestParam(required = false,
					defaultValue = "1") Integer pageNo,
			@Parameter(description = "每页条数", example = "20") @RequestParam(required = false,
					defaultValue = "20") Integer pageSize) {
		if (categoryId != null) {
			return ApiResult.ok(skuService.listByCategory(storeId, categoryId, pageNo, pageSize));
		}
		if (productId == null) {
			// 无商品、无分类上下文：收银台在售目录（全部销售中 SKU，带商品主图）
			return ApiResult.ok(skuService.listOnSale(pageNo, pageSize));
		}
		return ApiResult.ok(skuService.listByProduct(productId));
	}

	@PostMapping("/{id}/on-shelf")
	@PreAuthorize("hasAuthority('art:sku:manage')")
	@Operation(summary = "上架 SKU（商品须销售中）")
	public ApiResult<Void> onShelf(@Parameter(description = "SKU ID", example = "1") @PathVariable Long id) {
		skuService.onShelf(id);
		return ApiResult.ok();
	}

	@PostMapping("/{id}/off-shelf")
	@PreAuthorize("hasAuthority('art:sku:manage')")
	@Operation(summary = "下架 SKU")
	public ApiResult<Void> offShelf(@Parameter(description = "SKU ID", example = "1") @PathVariable Long id) {
		skuService.offShelf(id);
		return ApiResult.ok();
	}

}