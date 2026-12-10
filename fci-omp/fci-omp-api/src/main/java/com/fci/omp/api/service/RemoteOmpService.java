package com.fci.omp.api.service;

import com.fci.omp.api.dto.ChannelSellableResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;

@FeignClient(contextId = "remoteOmpService", name = "fci-omp",
		path = "/inner/omp", url = "${fci.omp.base-url}")
public interface RemoteOmpService {

	@GetMapping("/sellable")
	ChannelSellableResponse sellable(@RequestParam("skuId") Long skuId, @RequestParam("storeId") Long storeId,
			@RequestParam("channel") String channel);

	/**
	 * 查询「SKU+门店+渠道」的分配比例，未配置返回 1。
	 */
	@GetMapping("/channel/ratio")
	BigDecimal channelRatio(@RequestParam("skuId") Long skuId, @RequestParam("storeId") Long storeId,
			@RequestParam("channel") String channel);

	/**
	 * 停售下架：把该「SKU+门店」全部渠道分配置为停售并转保守，重复调用幂等。
	 */
	@PostMapping("/off-shelf")
	void offShelf(@RequestParam("skuId") Long skuId, @RequestParam("storeId") Long storeId);
}