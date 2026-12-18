package com.fci.fin.remote;

import com.fci.common.api.ApiResult;
import com.fci.fin.remote.dto.OrderPayInfoDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;

/**
 * 【TODO-跨模块】FIN 依赖订单域，订单域由 fci-oms 提供 /inner/order 实现。
 *
 * <p>需要订单域提供：① 支付前校验订单状态与应收金额；② 支付成功后回调推进订单状态；
 * ③ 按订单号取金额（发票/对账校验）。</p>
 *
 * @author 韩德沛 2400580417
 */
@FeignClient(contextId = "remoteOrderServiceFin", name = "fci-oms", path = "/inner/order",
		url = "${fci.oms.base-url:http://localhost:9600}")
public interface RemoteOrderService {

	/**
	 * TODO(订单域): 取订单支付要素（状态、应收、门店、订单号）。
	 */
	@GetMapping("/pay-info")
	ApiResult<OrderPayInfoDTO> payInfo(@RequestParam("orderId") Long orderId);

	/**
	 * TODO(订单域): 支付成功后推进订单状态（payOrder），失败整笔回滚等平台重试。
	 */
	@PostMapping("/paid")
	ApiResult<Void> notifyPaid(@RequestParam("orderId") Long orderId, @RequestParam("payNo") String payNo,
			@RequestParam("amount") BigDecimal amount);

}
