package com.fci.omp.api.service;

import com.fci.common.api.ApiResult;
import com.fci.omp.api.dto.ChannelSellable;
import com.fci.omp.api.dto.MappingResult;
import com.fci.omp.api.dto.PlatformResolveCmd;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;

@FeignClient(contextId = "remoteOmpService", name = "fci-omp",
		url = "${fci.omp.base-url:http://localhost:9400}")
public interface RemoteOmpService {

	@GetMapping("/inner/omp/sellable")
	ApiResult<ChannelSellable> sellable(@RequestParam("skuId") Long skuId, @RequestParam("storeId") Long storeId,
			@RequestParam("channel") String channel);

	/**
	 * 查询「SKU+门店+渠道」的分配比例，未配置返回 1。
	 */
	@GetMapping("/inner/omp/channel/ratio")
	ApiResult<BigDecimal> channelRatio(@RequestParam("skuId") Long skuId, @RequestParam("storeId") Long storeId,
			@RequestParam("channel") String channel);

	/**
	 * 停售下架：把该「SKU+门店」全部渠道分配置为停售并转保守，重复调用幂等。
	 */
	@PostMapping("/inner/omp/off-shelf")
	ApiResult<Void> offShelf(@RequestParam("skuId") Long skuId, @RequestParam("storeId") Long storeId);

	/**
	 * 解析平台订单行的本地映射与价差（OMP_004 映射缺失 / OMP_005 价差超限）。
	 */
	@PostMapping("/inner/omp/resolve")
	ApiResult<MappingResult> resolve(@RequestBody PlatformResolveCmd cmd);

	/**
	 * 重算并下发某「SKU+门店」下所有渠道的可售量。
	 */
	@PostMapping("/inner/omp/publish-sellable")
	ApiResult<Void> publishSellable(@RequestParam("skuId") Long skuId, @RequestParam("storeId") Long storeId);
}