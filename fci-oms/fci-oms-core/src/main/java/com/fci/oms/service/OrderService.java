package com.fci.oms.service;

import com.fci.oms.dto.OrderCreateCmd;
import com.fci.oms.dto.OrderStatusLogVO;
import com.fci.oms.dto.OrderVO;
import com.fci.oms.entity.TOrder;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;

/**
 * 订单受理与支付流转（REQ-ORDER-005、BR-15/16/17）。
 *
 * @author fci
 */
public interface OrderService {

	/**
	 * 创建订单（UC-OMS-001），返回订单号；落库后支付超时时刻=创建+10min（BR-16）。
	 */
	String create(OrderCreateCmd cmd);

	/**
	 * 计算订单应收金额＝行成交额合计 + 配送费 + 包装费 - 优惠合计（下单计价复核用）。
	 */
	BigDecimal calcReceivable(OrderCreateCmd cmd);

	/**
	 * 支付回调推进订单（FIN 支付域调用）：金额校验→CAS 0→待拣货/待自提→自动建拣货任务。
	 */
	void notifyPaid(Long orderId, String payNo, BigDecimal amount);

	/**
	 * 取消订单（仅待支付可取消）。
	 */
	void cancel(String orderNo, String reason);

	/**
	 * 支付超时关单扫描（BR-16，系统任务）。
	 */
	int timeoutClose();

	/**
	 * 自提核销（UC-STORE-002）：校验核销码，5-待自提→6-已完成。
	 */
	void verifyPickup(String orderNo, String pickupCode);

	OrderVO getByOrderNo(String orderNo);

	OrderVO getById(Long orderId);

	Page<OrderVO> list(Long memberId, Long storeId, Byte status, int page, int size);

	java.util.List<OrderStatusLogVO> statusLog(Long orderId);

	TOrder requireOrder(Long orderId);

}
