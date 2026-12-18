package com.fci.art.api;

import com.fci.common.api.ApiResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.List;

/**
 * 商品与定价域内部服务（供 fci-oms 下单计价、fci-store/fci-omp 价差判定、
 * fci-pur/fci-stk 分级与临期阈值等消费）。
 *
 * <p>
 * 返回体为 {@link ApiResult} 响应壳（成功 {@code code="0"}），消费方取 {@code data}；
 * url 默认走注册中心负载均衡；直连调试时可配置 {@code fci.art.base-url}。
 * </p>
 *
 * @author fci
 */
@FeignClient(contextId = "remoteArtService", name = "fci-art",
		url = "${fci.art.base-url:http://localhost:9500}",
		configuration = ArtFeignInnerConfig.class)
public interface RemoteArtService {

	/**
	 * SKU 摘要（STORE/OMP 价差判定契约：/inner/art/sku/{skuId}）。
	 */
	@GetMapping("/inner/art/sku/{skuId}")
	ApiResult<SkuInfoVO> getSku(@PathVariable("skuId") Long skuId);

	/**
	 * 品类临期阈值天数（BR-13，PUR/STK 引用）。
	 */
	@GetMapping("/inner/art/categories/{categoryId}/near-expiry-days")
	ApiResult<Integer> getNearExpiryDays(@PathVariable("categoryId") Long categoryId);

	/**
	 * 果品分级标准（BR-08，PUR 验收定级引用）。
	 */
	@GetMapping("/inner/art/grade-standards")
	ApiResult<List<GradeStandardVO>> listGradeStandards(@RequestParam("categoryId") Long categoryId);

	/**
	 * 商品计价（BR-04/05/06/14，OMS 下单计价引用；memberId 为空按散客计）。
	 */
	@GetMapping("/inner/art/price/calc")
	ApiResult<PriceCalcResultVO> calcPrice(@RequestParam("skuId") Long skuId, @RequestParam("storeId") Long storeId,
			@RequestParam(value = "qty", required = false) BigDecimal qty,
			@RequestParam(value = "memberId", required = false) Long memberId);

	/**
	 * 线上可售 SKU 目录（OMP 线上下单/陈列引用）：按门店+分类过滤，仅销售中且线上可见的 SKU，分页返回。
	 */
	@GetMapping("/inner/art/skus/sellable")
	ApiResult<java.util.List<SkuInfoVO>> listSellable(@RequestParam("storeId") Long storeId,
			@RequestParam(value = "categoryId", required = false) Long categoryId,
			@RequestParam(value = "pageNo", required = false, defaultValue = "1") Integer pageNo,
			@RequestParam(value = "pageSize", required = false, defaultValue = "20") Integer pageSize);

}