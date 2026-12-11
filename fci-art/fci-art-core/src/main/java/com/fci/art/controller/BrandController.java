package com.fci.art.controller;

import com.fci.art.dto.BrandSaveCmd;
import com.fci.art.dto.BrandVO;
import com.fci.art.service.BrandService;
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
 * 品牌接口（REQ-PROD-001）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/brands")
@Tag(name = "商品品牌")
public class BrandController {

	private final BrandService brandService;

	@PostMapping
	@PreAuthorize("hasAuthority('art:brand:manage')")
	@Operation(summary = "新建或修改品牌（名称唯一）")
	public ApiResult<Long> save(@Valid @RequestBody BrandSaveCmd cmd) {
		return ApiResult.ok(brandService.save(cmd));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('art:brand:view')")
	@Operation(summary = "品牌详情")
	public ApiResult<BrandVO> getById(@Parameter(description = "品牌ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(brandService.getById(id));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('art:brand:view')")
	@Operation(summary = "品牌列表（关键词或状态筛选）")
	public ApiResult<List<BrandVO>> list(
			@Parameter(description = "名称关键词", example = "果切")
			@RequestParam(required = false, defaultValue = "") String keyword,
			@Parameter(description = "状态：0-停用 1-启用", example = "1")
			@RequestParam(required = false, defaultValue = "1") Integer status) {
		return ApiResult.ok(brandService.list(keyword, status == null ? null : status.byteValue()));
	}

}