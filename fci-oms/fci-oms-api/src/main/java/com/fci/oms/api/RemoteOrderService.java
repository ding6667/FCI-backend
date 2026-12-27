package com.fci.oms.api;

import com.fci.common.api.ApiResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;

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

	/**
	 * 订单支付要素（FIN 支付前校验，对应 {@code GET /inner/order/pay-info}）。
	 */
	@GetMapping("/inner/order/pay-info")
	ApiResult<OrderPayInfoVO> payInfo(@RequestParam("orderId") Long orderId);

	/**
	 * 支付成功回执（FIN 回调成功推进订单，对应 {@code POST /inner/order/paid}）。
	 */
	@PostMapping("/inner/order/paid")
	ApiResult<Void> notifyPaid(@RequestParam("orderId") Long orderId, @RequestParam("payNo") String payNo,
			@RequestParam("amount") BigDecimal amount);

	/**
	 * 按订单号取订单摘要（I13，顾客端发票开具前校验）。
	 */
	@GetMapping("/inner/oms/orders/by-no/{orderNo}")
	ApiResult<java.util.Map<String, Object>> orderByNo(@PathVariable("orderNo") String orderNo);

	/**
	 * 会员已完成订单摘要列表（I14，顾客端可开票订单）。
	 */
	@GetMapping("/inner/oms/orders/finished")
	ApiResult<java.util.List<java.util.Map<String, Object>>> finishedOrders(@RequestParam("memberId") Long memberId);

	/**
	 * 会员最近订单（供 AI 问果只读查询，limit 1–10）。
	 */
	@GetMapping("/inner/oms/orders/recent")
	ApiResult<java.util.List<java.util.Map<String, Object>>> recentOrders(@RequestParam("memberId") Long memberId,
			@RequestParam(value = "limit", required = false, defaultValue = "5") Integer limit);

}