package com.fci.art.controller;

import com.fci.art.api.PriceCalcResultVO;
import com.fci.art.dto.NearExpiryDiscountCmd;
import com.fci.art.dto.PricePlanVO;
import com.fci.art.service.PricePlanService;
import com.fci.art.service.PricingService;
import com.fci.common.api.ApiResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * 定价接口（REQ-PROD-005/006，BR-01/02/04/05/07/14）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/prices")
@Tag(name = "定价")
public class PricingController {

	private final PricingService pricingService;

	private final PricePlanService pricePlanService;

	@GetMapping("/calc")
	@PreAuthorize("hasAuthority('art:price:view')")
	@Operation(summary = "商品计价（BR-04/05 优先级取价）")
	public ApiResult<PriceCalcResultVO> calcPrice(
			@Parameter(description = "SKU ID", example = "1") @RequestParam(required = false, defaultValue = "1") Long skuId,
			@Parameter(description = "门店ID，空按全店", example = "1")
			@RequestParam(required = false, defaultValue = "1") Long storeId,
			@Parameter(description = "购买数量（散称按重）", example = "1.5")
			@RequestParam(required = false, defaultValue = "1.5") BigDecimal qty,
			@Parameter(description = "会员ID，空为散客", example = "1")
			@RequestParam(required = false, defaultValue = "1") Long memberId) {
		return ApiResult.ok(pricePlanService.calcPrice(skuId, storeId, qty, memberId));
	}

	@GetMapping("/effective")
	@PreAuthorize("hasAuthority('art:price:view')")
	@Operation(summary = "生效价格清单（按门店+时点过滤，priority 升序）")
	public ApiResult<List<PricePlanVO>> listEffectivePrice(
			@Parameter(description = "SKU ID", example = "1") @RequestParam Long skuId,
			@Parameter(description = "门店ID，空按全部门店", example = "1") @RequestParam(required = false) Long storeId,
			@Parameter(description = "时点，空取当前时间", example = "2026-12-18T00:00:00Z")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant at) {
		return ApiResult.ok(pricingService.listEffectivePrice(skuId, storeId, at));
	}

	@PostMapping("/near-expiry-discount")
	@PreAuthorize("hasAuthority('art:price:manage')")
	@Operation(summary = "临期阶梯折价（BR-05/07/14，写 price_type=4 价格方案）")
	public ApiResult<Void> applyNearExpiryDiscount(@Valid @RequestBody NearExpiryDiscountCmd cmd) {
		pricingService.applyNearExpiryDiscount(cmd.getBatchId(), cmd.getRate(), cmd.getApprovalId(),
				cmd.getApprovalNo());
		return ApiResult.ok();
	}

	@GetMapping("/cost-protection")
	@PreAuthorize("hasAuthority('art:price:view')")
	@Operation(summary = "成本保护线校验（BR-14，只读）")
	public ApiResult<Boolean> checkCostProtection(
			@Parameter(description = "SKU ID", example = "1") @RequestParam Long skuId,
			@Parameter(description = "拟用价格", example = "39.90") @RequestParam BigDecimal price) {
		return ApiResult.ok(pricingService.checkCostProtection(skuId, price));
	}

	@GetMapping("/round")
	@PreAuthorize("hasAuthority('art:price:view')")
	@Operation(summary = "金额舍入（BR-01 单点舍入，DECIMAL(10,2)）")
	public ApiResult<BigDecimal> roundAmount(
			@Parameter(description = "未舍入金额", example = "19.994") @RequestParam BigDecimal raw,
			@Parameter(description = "计量方式：1-散称 2-计件", example = "1")
			@RequestParam(required = false, defaultValue = "1") Integer weighType) {
		return ApiResult.ok(pricingService.roundAmount(raw, weighType));
	}

}