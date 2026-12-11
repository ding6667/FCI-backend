package com.fci.art.controller;

import com.fci.art.dto.CategorySaveCmd;
import com.fci.art.dto.CategoryVO;
import com.fci.art.service.CategoryService;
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
 * 商品分类接口（REQ-PROD-002，UC-ART-002）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/categories")
@Tag(name = "商品分类")
public class CategoryController {

	private final CategoryService categoryService;

	@PostMapping
	@PreAuthorize("hasAuthority('art:category:manage')")
	@Operation(summary = "新建或修改分类（编码唯一，最多4级）")
	public ApiResult<Long> save(@Valid @RequestBody CategorySaveCmd cmd) {
		return ApiResult.ok(categoryService.save(cmd));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('art:category:view')")
	@Operation(summary = "分类详情")
	public ApiResult<CategoryVO> getById(@Parameter(description = "分类ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(categoryService.getById(id));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('art:category:view')")
	@Operation(summary = "子分类列表（parentId 空为顶级）")
	public ApiResult<List<CategoryVO>> listChildren(
			@Parameter(description = "父分类ID，0 或空为顶级", example = "0")
			@RequestParam(required = false, defaultValue = "0") Long parentId) {
		return ApiResult.ok(categoryService.listChildren(parentId));
	}

	@GetMapping("/search")
	@PreAuthorize("hasAuthority('art:category:view')")
	@Operation(summary = "按名称关键词检索（空则全量）")
	public ApiResult<List<CategoryVO>> search(
			@Parameter(description = "名称关键词", example = "水果")
			@RequestParam(required = false, defaultValue = "") String keyword) {
		return ApiResult.ok(categoryService.listByKeyword(keyword));
	}

	@GetMapping("/{id}/near-expiry-days")
	@PreAuthorize("hasAuthority('art:category:view')")
	@Operation(summary = "临期阈值天数（BR-13，PUR/STK 引用）")
	public ApiResult<Integer> nearExpiryDays(@Parameter(description = "分类ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(categoryService.nearExpiryDays(id));
	}

	@PostMapping("/{id}/disable")
	@PreAuthorize("hasAuthority('art:category:manage')")
	@Operation(summary = "停用分类（无子分类且无商品时允许）")
	public ApiResult<Void> disable(@Parameter(description = "分类ID", example = "1") @PathVariable Long id) {
		categoryService.disable(id);
		return ApiResult.ok();
	}

}