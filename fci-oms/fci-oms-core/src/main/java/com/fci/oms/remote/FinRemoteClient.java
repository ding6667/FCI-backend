package com.fci.oms.remote;

import com.fci.fin.api.RemoteFinService;
import com.fci.fin.dto.PaymentDtos.PayCreateCmd;
import com.fci.fin.dto.PaymentDtos.PaymentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 支付域内部调用封装（下单建支付单）。
 *
 * @author fci
 */
@Component
@RequiredArgsConstructor
public class FinRemoteClient {

	private final RemoteFinService remoteFinService;

	public PaymentVO createPayment(PayCreateCmd cmd) {
		return RemoteCallSupport.unwrap(remoteFinService.createPayment(cmd), "建支付单");
	}

}