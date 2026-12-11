package com.fci.art.controller;

import com.fci.art.dto.ProductSaveCmd;
import com.fci.art.dto.ProductVO;
import com.fci.art.service.ProductService;
import com.fci.common.api.ApiResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 商品 SPU 接口（REQ-PROD-001 档案、REQ-PROD-006 上架、REQ-PROD-007 下架，UC-ART-001/009）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/products")
@Tag(name = "商品档案")
public class ProductController {

	private final ProductService productService;

	@PostMapping
	@PreAuthorize("hasAuthority('art:product:manage')")
	@Operation(summary = "新建或修改商品档案（编码唯一，四态状态机）")
	public ApiResult<Long> save(@Valid @RequestBody ProductSaveCmd cmd) {
		return ApiResult.ok(productService.save(cmd));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('art:product:view')")
	@Operation(summary = "商品详情")
	public ApiResult<ProductVO> getById(@Parameter(description = "商品ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(productService.getById(id));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('art:product:view')")
	@Operation(summary = "商品分页列表（分类/状态/名称筛选）")
	public ApiResult<Page<ProductVO>> list(
			@Parameter(description = "分类ID", example = "1") @RequestParam(required = false, defaultValue = "1") Long categoryId,
			@Parameter(description = "状态：0-草稿 1-在库 2-销售中 3-已下架", example = "2")
			@RequestParam(required = false, defaultValue = "1") Integer status,
			@Parameter(description = "名称关键词", example = "苹果")
			@RequestParam(required = false, defaultValue = "") String keyword,
			@Parameter(description = "页码，从0开始", example = "0") @RequestParam(required = false, defaultValue = "0") int page,
			@Parameter(description = "每页条数", example = "10") @RequestParam(required = false, defaultValue = "10") int size) {
		return ApiResult.ok(productService.list(categoryId, status == null ? null : status.byteValue(), keyword, page, size));
	}

	@PostMapping("/{id}/on-stock")
	@PreAuthorize("hasAuthority('art:product:manage')")
	@Operation(summary = "入库（草稿→在库）")
	public ApiResult<Void> onStock(@Parameter(description = "商品ID", example = "1") @PathVariable Long id) {
		productService.onStock(id);
		return ApiResult.ok();
	}

	@PostMapping("/{id}/on-shelf")
	@PreAuthorize("hasAuthority('art:product:manage')")
	@Operation(summary = "上架销售（在库/已下架→销售中）")
	public ApiResult<Void> onShelf(@Parameter(description = "商品ID", example = "1") @PathVariable Long id) {
		productService.onShelf(id);
		return ApiResult.ok();
	}

	@PostMapping("/{id}/off-shelf")
	@PreAuthorize("hasAuthority('art:product:manage')")
	@Operation(summary = "下架停售（销售中→已下架）")
	public ApiResult<Void> offShelf(@Parameter(description = "商品ID", example = "1") @PathVariable Long id,
			@Parameter(description = "下架原因", example = "季节结束")
			@RequestParam(required = false, defaultValue = "") String reason) {
		productService.offShelf(id, reason);
		return ApiResult.ok();
	}

}