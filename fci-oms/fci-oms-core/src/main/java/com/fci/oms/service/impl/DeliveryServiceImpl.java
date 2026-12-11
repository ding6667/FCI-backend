package com.fci.oms.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.oms.constant.OmsConstants;
import com.fci.oms.dto.DeliveryCreateCmd;
import com.fci.oms.dto.DeliveryDispatchCmd;
import com.fci.oms.dto.DeliveryVO;
import com.fci.oms.entity.TDeliveryOrder;
import com.fci.oms.entity.TOrder;
import com.fci.oms.entity.TOrderStatusLog;
import com.fci.oms.repository.DeliveryOrderRepository;
import com.fci.oms.repository.OrderRepository;
import com.fci.oms.repository.OrderStatusLogRepository;
import com.fci.oms.security.OperatorContext;
import com.fci.oms.service.DeliveryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 配送与签收实现（REQ-ORDER-007、UC-OMS-007、BR-15 承诺送达、BR-20 运力择优、BR-21 超时赔付）。
 *
 * <p>
 * 运力调度（骑手接单/平台派单）与距离矩阵依赖 OMP 运营域运力接口，TODO 占位。
 * </p>
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class DeliveryServiceImpl implements DeliveryService {

	private final DeliveryOrderRepository deliveryOrderRepository;

	private final OrderRepository orderRepository;

	private final OrderStatusLogRepository orderStatusLogRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public String create(DeliveryCreateCmd cmd) {
		TOrder order = orderRepository.findById(cmd.getOrderId())
			.orElseThrow(() -> new BizException(OmsConstants.ERR_ORDER_NOT_FOUND, "订单不存在：" + cmd.getOrderId()));
		if (order.getStatus() != OmsConstants.ORDER_DELIVERING) {
			throw new BizException(OmsConstants.ERR_ORDER_STATUS_INVALID, "仅配送中订单可创建配送单");
		}
		TDeliveryOrder delivery = new TDeliveryOrder();
		delivery.setDeliveryNo(nextDeliveryNo());
		delivery.setOrderId(order.getId());
		delivery.setStoreId(order.getStoreId());
		delivery.setPlatformId(cmd.getPlatformId());
		delivery.setAreaId(cmd.getAreaId());
		delivery.setDeliveryType(cmd.getDeliveryType() == null ? (byte) 1 : cmd.getDeliveryType().byteValue());
		delivery.setDistanceKm(cmd.getDistanceKm());
		delivery.setPromiseArriveTime(cmd.getPromiseArriveTime());
		delivery.setDeliveryFee(cmd.getDeliveryFee() == null ? java.math.BigDecimal.ZERO : cmd.getDeliveryFee());
		delivery.setSignStatus(OmsConstants.SIGN_UNSIGNED);
		delivery.setOvertimeMinutes(0);
		delivery.setStatus(OmsConstants.DELIVERY_WAIT_DISPATCH);
		Instant now = Instant.now();
		delivery.setCreateTime(now);
		delivery.setUpdateTime(now);
		delivery.setIsDeleted((byte) 0);
		// TODO(OMP 运营域)：运力择优（BR-20 距离/价格/时效）
		deliveryOrderRepository.save(delivery);
		return delivery.getDeliveryNo();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void dispatch(String deliveryNo, DeliveryDispatchCmd cmd) {
		TDeliveryOrder delivery = requireDelivery(deliveryNo);
		if (delivery.getStatus() != OmsConstants.DELIVERY_WAIT_DISPATCH) {
			throw new BizException(OmsConstants.ERR_DELIVERY_STATUS_INVALID, "仅待派单可派单：" + delivery.getStatus());
		}
		delivery.setStatus(OmsConstants.DELIVERY_DISPATCHED);
		delivery.setRiderEmpId(cmd.getRiderEmpId());
		delivery.setRiderName(cmd.getRiderName());
		delivery.setRiderPhone(cmd.getRiderPhone());
		delivery.setPackageNo(cmd.getPackageNo());
		delivery.setDispatchTime(Instant.now());
		delivery.setUpdateTime(Instant.now());
		deliveryOrderRepository.save(delivery);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void pickup(String deliveryNo) {
		TDeliveryOrder delivery = requireDelivery(deliveryNo);
		if (delivery.getStatus() != OmsConstants.DELIVERY_DISPATCHED) {
			throw new BizException(OmsConstants.ERR_DELIVERY_STATUS_INVALID, "仅已派单可取货：" + delivery.getStatus());
		}
		delivery.setStatus(OmsConstants.DELIVERY_DELIVERING);
		delivery.setPickupTime(Instant.now());
		delivery.setUpdateTime(Instant.now());
		deliveryOrderRepository.save(delivery);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void arrive(String deliveryNo, Byte signStatus, String abnormalReason) {
		TDeliveryOrder delivery = requireDelivery(deliveryNo);
		if (delivery.getStatus() != OmsConstants.DELIVERY_DELIVERING) {
			throw new BizException(OmsConstants.ERR_DELIVERY_STATUS_INVALID, "仅配送中可送达：" + delivery.getStatus());
		}
		TOrder order = orderRepository.findById(delivery.getOrderId())
			.orElseThrow(() -> new BizException(OmsConstants.ERR_ORDER_NOT_FOUND, "订单不存在：" + delivery.getOrderId()));
		Instant now = Instant.now();
		delivery.setStatus(OmsConstants.DELIVERY_ARRIVED);
		delivery.setSignStatus(signStatus == null ? OmsConstants.SIGN_SIGNED : signStatus);
		delivery.setArriveTime(now);
		delivery.setAbnormalReason(abnormalReason);
		// BR-21：超时赔付依据（承诺送达→实际送达）
		if (delivery.getPromiseArriveTime() != null && now.isAfter(delivery.getPromiseArriveTime())) {
			long overtime = Duration.between(delivery.getPromiseArriveTime(), now).toMinutes();
			delivery.setOvertimeMinutes((int) Math.max(overtime, 1));
		}
		delivery.setUpdateTime(now);
		deliveryOrderRepository.save(delivery);

		if (signStatus == null || signStatus == OmsConstants.SIGN_SIGNED) {
			byte from = order.getStatus();
			order.setStatus(OmsConstants.ORDER_FINISHED);
			order.setArriveTime(now);
			order.setFinishTime(now);
			order.setUpdateTime(now);
			orderRepository.save(order);
			appendLog(order, from, OmsConstants.ORDER_FINISHED, "DELIVERY_ARRIVE", (byte) 5, null, deliveryNo);
			if (delivery.getOvertimeMinutes() > 0) {
				// TODO(OMP 运营域/employee 审批中心)：超时自动生成赔付（BR-21 标准金额）
				appendLog(order, order.getStatus(), order.getStatus(), "OVERTIME_COMP_PENDING", (byte) 3, null,
						"overtimeMinutes=" + delivery.getOvertimeMinutes());
			}
		}
		else {
			// 拒收：订单转入售后流程
			order.setStatus(OmsConstants.ORDER_AFTER_SALE);
			order.setUpdateTime(now);
			orderRepository.save(order);
			appendLog(order, OmsConstants.ORDER_DELIVERING, OmsConstants.ORDER_AFTER_SALE, "DELIVERY_REJECT", (byte) 5,
					null, abnormalReason);
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void cancel(String deliveryNo, String reason) {
		TDeliveryOrder delivery = requireDelivery(deliveryNo);
		if (delivery.getStatus() == OmsConstants.DELIVERY_FINISHED || delivery.getStatus() == OmsConstants.DELIVERY_CANCELLED) {
			throw new BizException(OmsConstants.ERR_DELIVERY_STATUS_INVALID, "当前状态不可取消：" + delivery.getStatus());
		}
		delivery.setStatus(OmsConstants.DELIVERY_CANCELLED);
		delivery.setAbnormalReason(reason);
		delivery.setUpdateTime(Instant.now());
		deliveryOrderRepository.save(delivery);
	}

	@Override
	public DeliveryVO getByDeliveryNo(String deliveryNo) {
		return toVO(requireDelivery(deliveryNo));
	}

	@Override
	public List<DeliveryVO> listByOrder(Long orderId) {
		return deliveryOrderRepository.findByOrderId(orderId).stream().map(this::toVO).toList();
	}

	@Override
	public Page<DeliveryVO> list(Long storeId, Byte status, Long riderEmpId, int page, int size) {
		PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.max(size, 1),
				Sort.by(Sort.Direction.DESC, "createTime"));
		Page<TDeliveryOrder> data;
		if (riderEmpId != null) {
			data = deliveryOrderRepository.findByRiderEmpId(riderEmpId, pageRequest);
		}
		else if (storeId != null && status != null) {
			data = deliveryOrderRepository.findByStoreIdAndStatus(storeId, status, pageRequest);
		}
		else if (storeId != null) {
			data = deliveryOrderRepository.findByStoreId(storeId, pageRequest);
		}
		else if (status != null) {
			data = deliveryOrderRepository.findByStatus(status, pageRequest);
		}
		else {
			data = deliveryOrderRepository.findAll(pageRequest);
		}
		return data.map(this::toVO);
	}

	private TDeliveryOrder requireDelivery(String deliveryNo) {
		if (StrUtil.isBlank(deliveryNo)) {
			throw new BizException(ErrorCode.COMMON_400, "配送单号不能为空");
		}
		return deliveryOrderRepository.findByDeliveryNo(deliveryNo)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "配送单不存在：" + deliveryNo));
	}

	private String nextDeliveryNo() {
		return "DL" + System.currentTimeMillis() + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
	}

	private void appendLog(TOrder order, Byte from, Byte to, String event, Byte operatorType, Long operatorId,
			String remark) {
		TOrderStatusLog logEntry = new TOrderStatusLog();
		logEntry.setOrderId(order.getId());
		logEntry.setOrderNo(order.getOrderNo());
		logEntry.setFromStatus(from);
		logEntry.setToStatus(to);
		logEntry.setEvent(event);
		logEntry.setOperatorType(operatorType);
		logEntry.setOperatorId(operatorId);
		logEntry.setRemark(remark);
		logEntry.setCreateTime(Instant.now());
		orderStatusLogRepository.save(logEntry);
	}

	private DeliveryVO toVO(TDeliveryOrder delivery) {
		DeliveryVO vo = new DeliveryVO();
		vo.setId(delivery.getId());
		vo.setDeliveryNo(delivery.getDeliveryNo());
		vo.setOrderId(delivery.getOrderId());
		vo.setStoreId(delivery.getStoreId());
		vo.setPlatformId(delivery.getPlatformId());
		vo.setAreaId(delivery.getAreaId());
		vo.setDeliveryType(delivery.getDeliveryType());
		vo.setRiderName(delivery.getRiderName());
		vo.setRiderPhone(delivery.getRiderPhone());
		vo.setRiderEmpId(delivery.getRiderEmpId());
		vo.setPackageNo(delivery.getPackageNo());
		vo.setDistanceKm(delivery.getDistanceKm());
		vo.setPromiseArriveTime(delivery.getPromiseArriveTime());
		vo.setDispatchTime(delivery.getDispatchTime());
		vo.setPickupTime(delivery.getPickupTime());
		vo.setArriveTime(delivery.getArriveTime());
		vo.setSignStatus(delivery.getSignStatus());
		vo.setOvertimeMinutes(delivery.getOvertimeMinutes());
		vo.setDeliveryFee(delivery.getDeliveryFee());
		vo.setAbnormalReason(delivery.getAbnormalReason());
		vo.setStatus(delivery.getStatus());
		vo.setCreateTime(delivery.getCreateTime());
		return vo;
	}

}
