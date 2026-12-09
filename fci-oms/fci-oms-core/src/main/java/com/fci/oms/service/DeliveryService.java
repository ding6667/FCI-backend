package com.fci.oms.service;

import com.fci.oms.dto.DeliveryCreateCmd;
import com.fci.oms.dto.DeliveryDispatchCmd;
import com.fci.oms.dto.DeliveryVO;
import org.springframework.data.domain.Page;

import java.util.List;

/**
 * 配送与签收（REQ-ORDER-007、UC-OMS-007、BR-15/20/21）。
 *
 * @author fci
 */
public interface DeliveryService {

	String create(DeliveryCreateCmd cmd);

	void dispatch(String deliveryNo, DeliveryDispatchCmd cmd);

	void pickup(String deliveryNo);

	/**
	 * 送达签收：计算超时分钟数（BR-21 赔付依据），订单→6-已完成。
	 */
	void arrive(String deliveryNo, Byte signStatus, String abnormalReason);

	void cancel(String deliveryNo, String reason);

	DeliveryVO getByDeliveryNo(String deliveryNo);

	List<DeliveryVO> listByOrder(Long orderId);

	Page<DeliveryVO> list(Long storeId, Byte status, Long riderEmpId, int page, int size);

}
