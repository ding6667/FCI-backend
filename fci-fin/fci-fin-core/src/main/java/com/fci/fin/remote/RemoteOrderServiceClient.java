package com.fci.fin.remote;

import com.fci.common.api.ApiResult;
import com.fci.oms.api.OrderPayInfoVO;
import com.fci.oms.api.RemoteOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 订单域 Feign 调用封装（FIN → OMS），复用 {@code fci-oms-api} 契约并挂载 {@code OmsFeignInnerConfig} 内部签名。
 *
 * <p>
 * 回调成功推进订单属于跨域尽力而为：调用失败时由上层记录差异，不回滚本地支付成功。
 * </p>
 *
 * @author fci
 */
@Component
@EnableFeignClients(basePackages = "com.fci.oms.api")
@RequiredArgsConstructor
public class RemoteOrderServiceClient {

	private final RemoteOrderService remoteOrderService;

	/**
	 * 取订单支付要素（状态、应收金额等）；调用或返回失败时抛出，由调用方决定降级。
	 */
	public OrderPayInfoVO payInfo(Long orderId) {
		ApiResult<OrderPayInfoVO> result = remoteOrderService.payInfo(orderId);
		if (result == null || !ApiResult.SUCCESS_CODE.equals(result.getCode())) {
			throw new IllegalStateException("OMS.payInfo 返回失败：code="
					+ (result == null ? "null" : result.getCode()) + "，message="
					+ (result == null ? "null" : result.getMessage()));
		}
		return result.getData();
	}

	/**
	 * 支付成功回执，驱动 OMS 推进订单；返回失败时抛出以便调用方决策。
	 */
	public void notifyPaid(Long orderId, String payNo, BigDecimal amount) {
		ApiResult<Void> result = remoteOrderService.notifyPaid(orderId, payNo, amount);
		if (result == null || !ApiResult.SUCCESS_CODE.equals(result.getCode())) {
			throw new IllegalStateException("OMS.notifyPaid 返回失败：code="
					+ (result == null ? "null" : result.getCode()) + "，message="
					+ (result == null ? "null" : result.getMessage()));
		}
	}

}