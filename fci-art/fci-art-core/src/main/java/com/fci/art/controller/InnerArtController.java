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
import io.swagger.v3.oas.annotations.Operation;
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

	@GetMapping({"/sku/{skuId}", "/skus/{skuId}"})
	@Operation(summary = "SKU 摘要（STORE/OMP 价差判定、PUR/STK 批次校验）")
	public SkuInfoVO getSku(@PathVariable Long skuId) {
		TSku sku = skuRepository.findById(skuId).orElse(null);
		if (sku == null) {
			return null;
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
		return vo;
	}

	@GetMapping("/categories/{categoryId}/near-expiry-days")
	@Operation(summary = "品类临期阈值天数（BR-13）")
	public Integer getNearExpiryDays(@PathVariable Long categoryId) {
		return categoryRepository.findById(categoryId)
			.map(c -> c.getNearExpiryDays())
			.orElse(null);
	}

	@GetMapping("/grade-standards")
	@Operation(summary = "果品分级标准（BR-08，取品类下 SKU 已维护等级）")
	public List<GradeStandardVO> listGradeStandards(@RequestParam Long categoryId) {
		List<TProduct> products = productRepository.findByCategoryId(categoryId);
		if (products.isEmpty()) {
			return List.of();
		}
		return skuRepository.findByProductIdIn(products.stream().map(TProduct::getId).toList())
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
	}

	@GetMapping("/price/calc")
	@Operation(summary = "商品计价（BR-04/05/06/14，OMS 下单计价引用）")
	public PriceCalcResultVO calcPrice(@RequestParam Long skuId, @RequestParam(required = false) Long storeId,
			@RequestParam(required = false) BigDecimal qty, @RequestParam(required = false) Long memberId) {
		return pricePlanService.calcPrice(skuId, storeId, qty, memberId);
	}

}
