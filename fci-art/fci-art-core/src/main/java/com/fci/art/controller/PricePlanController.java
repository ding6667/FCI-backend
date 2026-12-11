package com.fci.art.controller;

import com.fci.art.api.PriceCalcResultVO;
import com.fci.art.dto.PricePlanSaveCmd;
import com.fci.art.dto.PricePlanVO;
import com.fci.art.service.PricePlanService;
import com.fci.common.api.ApiResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * 价格方案接口（REQ-PROD-005/006，BR-04/05/06/14）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/price-plans")
@Tag(name = "价格方案")
public class PricePlanController {

	private final PricePlanService pricePlanService;

	@PostMapping
	@PreAuthorize("hasAuthority('art:price:manage')")
	@Operation(summary = "新建或修改价格方案（到手价不得低于成本价）")
	public ApiResult<Long> save(@Valid @RequestBody PricePlanSaveCmd cmd) {
		return ApiResult.ok(pricePlanService.save(cmd));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('art:price:view')")
	@Operation(summary = "价格方案详情")
	public ApiResult<PricePlanVO> getById(@Parameter(description = "方案ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(pricePlanService.getById(id));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('art:price:view')")
	@Operation(summary = "按 SKU 列价格方案")
	public ApiResult<List<PricePlanVO>> listBySku(
			@Parameter(description = "SKU ID", example = "1") @RequestParam(required = false, defaultValue = "1") Long skuId) {
		return ApiResult.ok(pricePlanService.listBySku(skuId));
	}

	@PostMapping("/{id}/disable")
	@PreAuthorize("hasAuthority('art:price:manage')")
	@Operation(summary = "停用价格方案")
	public ApiResult<Void> disable(@Parameter(description = "方案ID", example = "1") @PathVariable Long id) {
		pricePlanService.disable(id);
		return ApiResult.ok();
	}

	@GetMapping("/calc")
	@PreAuthorize("hasAuthority('art:price:view')")
	@Operation(summary = "商品计价（BR-04/05 优先级取价，供 POS/OMS 询价）")
	public ApiResult<PriceCalcResultVO> calcPrice(
			@Parameter(description = "SKU ID", example = "1") @RequestParam(required = false, defaultValue = "1") Long skuId,
			@Parameter(description = "门店ID，空按全店", example = "1")
			@RequestParam(required = false, defaultValue = "1") Long storeId,
			@Parameter(description = "购买数量", example = "1.5")
			@RequestParam(required = false, defaultValue = "1.5") BigDecimal qty,
			@Parameter(description = "会员ID，空为散客", example = "1")
			@RequestParam(required = false, defaultValue = "1") Long memberId) {
		return ApiResult.ok(pricePlanService.calcPrice(skuId, storeId, qty, memberId));
	}

}