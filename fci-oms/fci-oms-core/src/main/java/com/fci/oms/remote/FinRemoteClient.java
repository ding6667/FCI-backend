package com.fci.oms.remote;

import com.fci.fin.api.RemoteFinService;
import com.fci.fin.dto.PaymentDtos.FinRefundCmd;
import com.fci.fin.dto.PaymentDtos.PayCreateCmd;
import com.fci.fin.dto.PaymentDtos.PaymentVO;
import com.fci.fin.dto.ReconDtos.CreditUsedVO;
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

	public PaymentVO getPayment(String payNo) {
		return RemoteCallSupport.unwrap(remoteFinService.getPayment(payNo), "查询支付流水");
	}

	public CreditUsedVO creditUsed(String channel) {
		return RemoteCallSupport.unwrap(remoteFinService.creditUsed(channel), "渠道挂账额度");
	}

	public String refund(FinRefundCmd cmd) {
		return RemoteCallSupport.unwrap(remoteFinService.refund(cmd), "原路退款");
	}

}