package com.fci.oms.api;

import com.fci.common.api.ApiResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * 订单域内部服务（供 fci-store 称重计价、fci-omp 平台来单等消费）。
 *
 * <p>
 * url 默认走注册中心负载均衡；直连调试时可配置 {@code fci.oms.base-url}。
 * </p>
 *
 * @author fci
 */
@FeignClient(contextId = "remoteOrderService", name = "fci-oms",
		url = "${fci.oms.base-url:http://localhost:9600}",
		configuration = OmsFeignInnerConfig.class)
public interface RemoteOrderService {

	/**
	 * 订单摘要（STORE/OMP 契约：/inner/oms/order/{orderId}）。
	 */
	@GetMapping("/inner/oms/order/{orderId}")
	ApiResult<OrderBriefVO> getOrderBrief(@PathVariable("orderId") Long orderId);

}