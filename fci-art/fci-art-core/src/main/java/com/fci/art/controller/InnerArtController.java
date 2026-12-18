package com.fci.art.controller;

import com.fci.art.api.GradeStandardVO;
import com.fci.art.api.PriceCalcResultVO;
import com.fci.art.api.SkuInfoVO;
import com.fci.art.entity.TProduct;
import com.fci.art.entity.TSku;
import com.fci.art.repository.CategoryRepository;
import com.fci.art.repository.ProductRepository;
import com.fci.art.repository.SkuRepository;
import com.fci.art.service.PricePlanService;
import com.fci.art.service.SkuService;
import com.fci.common.api.ApiResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

/**
 * 商品域内部接口，仅服务间调用（/inner/art/**），供 fci-oms 计价、fci-store/fci-omp 价差判定、
 * fci-pur/fci-stk 分级与临期阈值消费。
 *
 * <p>统一返回 {@link ApiResult} 响应壳，成功 {@code code="0"}，查不到时 {@code data=null}，
 * 不以 4xx 中断跨域降级。</p>
 *
 * @author fci
 */
@RestController
@RequestMapping("/inner/art")
@RequiredArgsConstructor
@Tag(name = "内部接口")
public class InnerArtController {

	private final SkuRepository skuRepository;

	private final ProductRepository productRepository;

	private final CategoryRepository categoryRepository;

	private final PricePlanService pricePlanService;

	private final SkuService skuService;

	@GetMapping({"/sku/{skuId}", "/skus/{skuId}"})
	@Operation(summary = "SKU 摘要（STORE/OMP 价差判定、PUR/STK 批次校验）")
	public ApiResult<SkuInfoVO> getSku(
			@Parameter(description = "SKU ID", example = "1") @PathVariable("skuId") Long skuId) {
		TSku sku = skuRepository.findById(skuId).orElse(null);
		if (sku == null) {
			return ApiResult.ok(null);
		}
		TProduct product = productRepository.findById(sku.getProductId()).orElse(null);
		SkuInfoVO vo = new SkuInfoVO();
		vo.setSkuId(sku.getId());
		vo.setSkuName(product == null ? sku.getSkuCode() : product.getProductName() + " " + sku.getSkuCode());
		vo.setUnitPrice(sku.getPrice());
		vo.setSpec(sku.getSpecJson());
		vo.setStatus(sku.getStatus());
		vo.setWeighType(sku.getWeighType());
		vo.setShelfLifeDays(sku.getShelfLifeDays() != null ? sku.getShelfLifeDays()
				: (product == null ? null : product.getShelfLifeDays()));
		vo.setTempZone(product == null ? null : product.getStorageCondition());
		return ApiResult.ok(vo);
	}

	@GetMapping("/categories/{categoryId}/near-expiry-days")
	@Operation(summary = "品类临期阈值天数（BR-13）")
	public ApiResult<Integer> getNearExpiryDays(
			@Parameter(description = "分类ID", example = "1") @PathVariable("categoryId") Long categoryId) {
		return ApiResult.ok(categoryRepository.findById(categoryId)
			.map(c -> c.getNearExpiryDays())
			.orElse(null));
	}

	@GetMapping("/grade-standards")
	@Operation(summary = "果品分级标准（BR-08，取品类下 SKU 已维护等级）")
	public ApiResult<List<GradeStandardVO>> listGradeStandards(
			@Parameter(description = "分类ID", example = "1") @RequestParam(value = "categoryId",
				required = false, defaultValue = "1") Long categoryId) {
		List<TProduct> products = productRepository.findByCategoryId(categoryId);
		if (products.isEmpty()) {
			return ApiResult.ok(List.of());
		}
		List<GradeStandardVO> standards = skuRepository
			.findByProductIdIn(products.stream().map(TProduct::getId).toList())
			.stream()
			.filter(s -> s.getGrade() != null && !s.getGrade().isBlank())
			.map(s -> {
				GradeStandardVO vo = new GradeStandardVO();
				vo.setCategoryId(categoryId);
				vo.setGrade(s.getGrade());
				vo.setDescription("等级 " + s.getGrade());
				return vo;
			})
			.sorted(Comparator.comparing(GradeStandardVO::getGrade))
			.distinct()
			.toList();
		return ApiResult.ok(standards);
	}

	@GetMapping("/price/calc")
	@Operation(summary = "商品计价（BR-04/05/06/14，OMS 下单计价引用）")
	public ApiResult<PriceCalcResultVO> calcPrice(
			@Parameter(description = "SKU ID", example = "1") @RequestParam(value = "skuId",
				required = false, defaultValue = "1") Long skuId,
			@Parameter(description = "门店ID，空按总部标价", example = "1") @RequestParam(value = "storeId",
					required = false, defaultValue = "1") Long storeId,
			@Parameter(description = "计价数量（散称按重），空按 1", example = "1.5") @RequestParam(value = "qty",
					required = false, defaultValue = "1.5") BigDecimal qty,
			@Parameter(description = "会员ID，空按散客计", example = "1") @RequestParam(value = "memberId",
					required = false, defaultValue = "1") Long memberId) {
		return ApiResult.ok(pricePlanService.calcPrice(skuId, storeId, qty, memberId));
	}

	@GetMapping("/skus/sellable")
	@Operation(summary = "线上可售 SKU 目录（OMP 引用，按门店/分类分页，仅销售中且线上可见）")
	public ApiResult<List<SkuInfoVO>> listSellable(
			@Parameter(description = "门店ID", example = "1") @RequestParam(value = "storeId", required = false) Long storeId,
			@Parameter(description = "分类ID，空则全量", example = "1") @RequestParam(value = "categoryId",
					required = false) Long categoryId,
			@Parameter(description = "页码，从1开始", example = "1") @RequestParam(value = "pageNo", required = false,
					defaultValue = "1") Integer pageNo,
			@Parameter(description = "每页条数", example = "20") @RequestParam(value = "pageSize", required = false,
					defaultValue = "20") Integer pageSize) {
		return ApiResult.ok(skuService.listSellable(storeId, categoryId, pageNo, pageSize));
	}

}