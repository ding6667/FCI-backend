package com.fci.oms.service;

import com.fci.oms.dto.RefundApplyCmd;
import com.fci.oms.dto.RefundRecordVO;

import java.util.List;

/**
 * 退款流水（REQ-ORDER-009、UC-OMS-009、BR-17/22/26/31）。
 *
 * @author fci
 */
public interface RefundService {

	/**
	 * 发起退款：幂等键去重（OMS_009），本地回写订单支付状态与明细行退量，平台退款与退券/扣积分 TODO。
	 */
	String apply(RefundApplyCmd cmd);

	/**
	 * 退款结果回写（支付平台/渠道回调后调用，或人工处理结果登记）。
	 */
	void finish(String refundNo, Byte refundStatus, String platformRefundNo, String failReason);

	RefundRecordVO getByRefundNo(String refundNo);

	List<RefundRecordVO> listByOrder(Long orderId);

}
