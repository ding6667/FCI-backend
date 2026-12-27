package com.fci.omp.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.omp.dto.mall.MallDtos.MallHomeVO;
import com.fci.omp.dto.mall.MallDtos.MallStoreVO;
import com.fci.omp.dto.mall.MallDtos.ProductCardVO;
import com.fci.omp.dto.mall.MallDtos.ProductDetailVO;
import com.fci.omp.service.MallCatalogService;
import com.fci.security.web.CurrentMemberResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 顾客端线上商城目录接口（O1/O2/O3/O10），网关 /api/omp/m/**。
 */
@RestController
@RequestMapping("/m")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('MALL_MEMBER')")
@Tag(name = "顾客端-线上商城")
public class OmpMallController {

	private final MallCatalogService catalogService;

	private final CurrentMemberResolver currentMember;

	@GetMapping("/home")
	@Operation(summary = "O1 首页聚合（门店/头茬/分类/商品/鲜报）")
	public ApiResult<MallHomeVO> home(@RequestParam(required = false) Long storeId) {
		return ApiResult.ok(catalogService.home(storeId, currentMember.requireId()));
	}

	@GetMapping("/products")
	@Operation(summary = "O2 商品列表（分类/关键词/分页）")
	public ApiResult<PageResult<ProductCardVO>> products(@RequestParam(required = false) Long storeId,
			@RequestParam(required = false) Long categoryId,
			@RequestParam(required = false) String keyword,
			@RequestParam(required = false, defaultValue = "1") int pageNum,
			@RequestParam(required = false, defaultValue = "50") int pageSize) {
		return ApiResult.ok(catalogService.products(storeId, categoryId, keyword, pageNum, pageSize,
				currentMember.requireId()));
	}

	@GetMapping("/products/{skuId}")
	@Operation(summary = "O3 商品详情")
	public ApiResult<ProductDetailVO> productDetail(@PathVariable Long skuId,
			@RequestParam(required = false) Long storeId) {
		return ApiResult.ok(catalogService.productDetail(skuId, storeId, currentMember.requireId()));
	}

	@GetMapping("/stores")
	@Operation(summary = "O10 门店列表（门店切换）")
	public ApiResult<List<MallStoreVO>> stores() {
		currentMember.requireId();
		return ApiResult.ok(catalogService.stores());
	}

}