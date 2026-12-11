package com.fci.oms.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.oms.constant.OmsConstants;
import com.fci.oms.dto.OrderCreateCmd;
import com.fci.oms.dto.OrderItemCmd;
import com.fci.oms.dto.OrderItemVO;
import com.fci.oms.dto.OrderStatusLogVO;
import com.fci.oms.dto.OrderVO;
import com.fci.oms.entity.TOrder;
import com.fci.oms.entity.TOrderItem;
import com.fci.oms.entity.TOrderStatusLog;
import com.fci.oms.entity.TPickTask;
import com.fci.oms.repository.OrderItemRepository;
import com.fci.oms.repository.OrderRepository;
import com.fci.oms.repository.OrderStatusLogRepository;
import com.fci.oms.repository.PickTaskRepository;
import com.fci.oms.security.OperatorContext;
import com.fci.oms.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 订单受理与支付流转实现（REQ-ORDER-005、UC-OMS-001、BR-15/16/17/29）。
 *
 * <p>
 * 跨模块调用一律 TODO 占位：计价复核→ART 商品域、锁批次/扣库存→STK 库存域、
 * 验券/核销/积分→CRM 会员域、支付创建→FIN 支付域、发布可售→OMP 运营域。
 * </p>
 *
 * @author fci
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

	private static final DateTimeFormatter ORDER_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

	private final OrderRepository orderRepository;

	private final OrderItemRepository orderItemRepository;

	private final OrderStatusLogRepository orderStatusLogRepository;

	private final PickTaskRepository pickTaskRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public String create(OrderCreateCmd cmd) {
		Long operatorId = OperatorContext.currentEmpId();
		// TODO(STORE 门店域)：校验 storeId 存在且营业中
		// TODO(ART 商品域)：逐行校验 sku 存在且在售，并以商品域计价结果复核快照价格
		// TODO(CRM 会员域)：校验会员券有效性；散客（memberId=0）跳过
		// TODO(STK 库存域)：散称行锁批次，计件行预占可售库存

		Instant now = Instant.now();
		TOrder order = new TOrder();
		order.setOrderNo(nextOrderNo(cmd.getChannel()));
		order.setMemberId(cmd.getMemberId() == null ? 0L : cmd.getMemberId());
		order.setStoreId(cmd.getStoreId());
		order.setPlatformId(cmd.getPlatformId() == null ? 0L : cmd.getPlatformId());
		order.setChannel(cmd.getChannel().byteValue());
		order.setOrderType(cmd.getOrderType() == null ? OmsConstants.ORDER_TYPE_DELIVERY : cmd.getOrderType().byteValue());
		order.setStatus(OmsConstants.ORDER_UNPAID);
		order.setPayStatus(OmsConstants.PAY_UNPAID);

		BigDecimal goodsAmount = BigDecimal.ZERO;
		BigDecimal discountAmount = BigDecimal.ZERO;
		int lineNo = 0;
		for (OrderItemCmd item : cmd.getItems()) {
			BigDecimal pay = item.getPayAmount() == null ? BigDecimal.ZERO : item.getPayAmount();
			goodsAmount = goodsAmount.add(pay);
			BigDecimal discount = item.getDiscountAmount() == null ? BigDecimal.ZERO : item.getDiscountAmount();
			discountAmount = discountAmount.add(discount);
			lineNo++;
		}
		BigDecimal freight = cmd.getFreightAmount() == null ? BigDecimal.ZERO : cmd.getFreightAmount();
		BigDecimal pack = cmd.getPackAmount() == null ? BigDecimal.ZERO : cmd.getPackAmount();
		BigDecimal receivable = goodsAmount.add(freight).add(pack).subtract(discountAmount);
		if (receivable.compareTo(BigDecimal.ZERO) < 0) {
			throw new BizException(ErrorCode.COMMON_400, "应收金额不能为负");
		}
		order.setGoodsAmount(goodsAmount);
		order.setDiscountAmount(discountAmount);
		order.setFreightAmount(freight);
		order.setPackAmount(pack);
		order.setReceivableAmount(receivable);
		order.setReceivedAmount(BigDecimal.ZERO);
		order.setMemberCouponId(cmd.getMemberCouponId());
		order.setPointsUsed(cmd.getPointsUsed() == null ? 0 : cmd.getPointsUsed());
		order.setPointsGained(0);
		order.setExpirePayTime(now.plus(Duration.ofMinutes(OmsConstants.PAY_EXPIRE_MINUTES)));
		order.setReceiverName(cmd.getReceiverName());
		order.setReceiverPhone(cmd.getReceiverPhone());
		order.setReceiverAddress(cmd.getReceiverAddress());
		order.setDeliveryDistanceKm(cmd.getDeliveryDistanceKm());
		order.setRemark(cmd.getRemark());
		order.setVersion(0);
		order.setCreateTime(now);
		order.setUpdateTime(now);
		order.setIsDeleted((byte) 0);
		orderRepository.save(order);

		int seq = 0;
		for (OrderItemCmd itemCmd : cmd.getItems()) {
			TOrderItem item = new TOrderItem();
			item.setOrderId(order.getId());
			item.setLineNo(++seq);
			item.setSkuId(itemCmd.getSkuId());
			item.setProductNameSnap(StrUtil.blankToDefault(itemCmd.getProductNameSnap(), ""));
			item.setSkuCodeSnap(StrUtil.blankToDefault(itemCmd.getSkuCodeSnap(), ""));
			item.setSpecJsonSnap(itemCmd.getSpecJsonSnap());
			item.setWeighType(itemCmd.getWeighType().byteValue());
			item.setQty(itemCmd.getQty());
			item.setEstNetWeight(itemCmd.getEstNetWeight());
			item.setUnitPrice(itemCmd.getUnitPrice());
			item.setOriginPrice(itemCmd.getOriginPrice());
			item.setDiscountType(itemCmd.getDiscountType() == null ? null : itemCmd.getDiscountType().byteValue());
			item.setDiscountAmount(itemCmd.getDiscountAmount() == null ? BigDecimal.ZERO : itemCmd.getDiscountAmount());
			item.setPayAmount(itemCmd.getPayAmount());
			item.setCostAmount(itemCmd.getCostAmount());
			item.setReturnQty(BigDecimal.ZERO);
			item.setReturnAmount(BigDecimal.ZERO);
			item.setSubStatus((byte) 0);
			item.setCreateTime(now);
			item.setUpdateTime(now);
			item.setIsDeleted((byte) 0);
			orderItemRepository.save(item);
		}

		appendLog(order, null, order.getStatus(), "CREATE", (byte) 1, operatorId, null);
		return order.getOrderNo();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void notifyPaid(Long orderId, String payNo, BigDecimal amount) {
		TOrder order = requireOrder(orderId);
		if (order.getStatus() != OmsConstants.ORDER_UNPAID) {
			if (order.getStatus() == OmsConstants.ORDER_WAIT_PICK
					|| order.getStatus() == OmsConstants.ORDER_WAIT_SELF_PICKUP) {
				return;
			}
			throw new BizException(OmsConstants.ERR_ORDER_STATUS_INVALID, "订单已非待支付状态：" + order.getStatus());
		}
		if (amount == null || amount.compareTo(order.getReceivableAmount()) != 0) {
			throw new BizException(OmsConstants.ERR_PAY_AMOUNT_MISMATCH,
					"支付金额与应收金额不一致：pay=" + amount + "，receivable=" + order.getReceivableAmount());
		}
		Instant now = Instant.now();
		// TODO(STK 库存域)：扣减锁定的批次/可售库存，散称行回填 batch_id
		// TODO(CRM 会员域)：核销会员券、发放积分（BR-31）
		// TODO(OMP 运营域)：发布商品可售标记（如营销预热库存）
		Byte toStatus = order.getOrderType() == OmsConstants.ORDER_TYPE_SELF_PICKUP
				? OmsConstants.ORDER_WAIT_SELF_PICKUP : OmsConstants.ORDER_WAIT_PICK;
		int updated = orderRepository.casPay(orderId, OmsConstants.ORDER_UNPAID, toStatus, OmsConstants.PAY_PAID, now);
		if (updated == 0) {
			throw new BizException(OmsConstants.ERR_ORDER_STATUS_INVALID, "订单状态已变化，支付推进失败");
		}
		order.setStatus(toStatus);
		order.setPayStatus(OmsConstants.PAY_PAID);
		order.setReceivedAmount(amount);
		if (toStatus == OmsConstants.ORDER_WAIT_SELF_PICKUP) {
			order.setPickupCode(nextPickupCode());
			orderRepository.save(order);
		}
		else {
			orderRepository.save(order);
			createPickTask(order);
		}
		appendLog(order, OmsConstants.ORDER_UNPAID, toStatus, "PAY_SUCCESS", (byte) 4, null, "payNo=" + payNo);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void cancel(String orderNo, String reason) {
		TOrder order = requirePo(orderNo);
		if (order.getStatus() != OmsConstants.ORDER_UNPAID) {
			throw new BizException(OmsConstants.ERR_ORDER_STATUS_INVALID, "仅待支付订单可取消");
		}
		order.setStatus(OmsConstants.ORDER_CANCELLED);
		order.setCancelReason(reason);
		order.setUpdateTime(Instant.now());
		orderRepository.save(order);
		// TODO(STK 库存域)：释放预占库存
		// TODO(CRM 会员域)：退回会员券
		appendLog(order, OmsConstants.ORDER_UNPAID, OmsConstants.ORDER_CANCELLED, "CANCEL", (byte) 1,
				OperatorContext.currentEmpId(), reason);
	}

	@Override
	@Scheduled(fixedDelay = 60_000, initialDelay = 30_000)
	@Transactional(rollbackFor = Exception.class)
	public int timeoutClose() {
		List<TOrder> expired = orderRepository.findByStatusAndExpirePayTimeBefore(OmsConstants.ORDER_UNPAID,
				Instant.now());
		for (TOrder order : expired) {
			order.setStatus(OmsConstants.ORDER_CANCELLED);
			order.setCancelReason("支付超时自动关单（BR-16）");
			order.setUpdateTime(Instant.now());
			orderRepository.save(order);
			appendLog(order, OmsConstants.ORDER_UNPAID, OmsConstants.ORDER_CANCELLED, "TIMEOUT_CLOSE", (byte) 3, null,
					null);
		}
		if (!expired.isEmpty()) {
			log.info("支付超时关单 {} 笔", expired.size());
		}
		return expired.size();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void verifyPickup(String orderNo, String pickupCode) {
		TOrder order = requirePo(orderNo);
		if (order.getStatus() != OmsConstants.ORDER_WAIT_SELF_PICKUP) {
			throw new BizException(OmsConstants.ERR_ORDER_STATUS_INVALID, "当前状态不可自提核销：" + order.getStatus());
		}
		if (StrUtil.isBlank(order.getPickupCode()) || !order.getPickupCode().equals(pickupCode)) {
			throw new BizException(OmsConstants.ERR_PICKUP_CODE_INVALID, "自提核销码错误");
		}
		Instant now = Instant.now();
		order.setStatus(OmsConstants.ORDER_FINISHED);
		order.setArriveTime(now);
		order.setFinishTime(now);
		order.setUpdateTime(now);
		orderRepository.save(order);
		appendLog(order, OmsConstants.ORDER_WAIT_SELF_PICKUP, OmsConstants.ORDER_FINISHED, "PICKUP_VERIFY", (byte) 2,
				OperatorContext.currentEmpId(), null);
	}

	@Override
	public OrderVO getByOrderNo(String orderNo) {
		return toVO(requirePo(orderNo));
	}

	@Override
	public OrderVO getById(Long orderId) {
		return toVO(requireOrder(orderId));
	}

	@Override
	public Page<OrderVO> list(Long memberId, Long storeId, Byte status, int page, int size) {
		PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.max(size, 1),
				Sort.by(Sort.Direction.DESC, "createTime"));
		Page<TOrder> data;
		if (memberId != null) {
			data = orderRepository.findByMemberId(memberId, pageRequest);
		}
		else if (storeId != null && status != null) {
			data = orderRepository.findByStoreIdAndStatus(storeId, status, pageRequest);
		}
		else if (storeId != null) {
			data = orderRepository.findByStoreId(storeId, pageRequest);
		}
		else if (status != null) {
			data = orderRepository.findByStatus(status, pageRequest);
		}
		else {
			data = orderRepository.findAll(pageRequest);
		}
		return data.map(this::toVO);
	}

	@Override
	public List<OrderStatusLogVO> statusLog(Long orderId) {
		requireOrder(orderId);
		return orderStatusLogRepository.findByOrderIdOrderByCreateTimeDesc(orderId).stream().map(this::toLogVO).toList();
	}

	@Override
	public TOrder requireOrder(Long orderId) {
		if (orderId == null) {
			throw new BizException(ErrorCode.COMMON_400, "订单ID不能为空");
		}
		return orderRepository.findById(orderId)
			.orElseThrow(() -> new BizException(OmsConstants.ERR_ORDER_NOT_FOUND, "订单不存在：" + orderId));
	}

	private TOrder requirePo(String orderNo) {
		if (StrUtil.isBlank(orderNo)) {
			throw new BizException(ErrorCode.COMMON_400, "订单号不能为空");
		}
		return orderRepository.findByOrderNo(orderNo)
			.orElseThrow(() -> new BizException(OmsConstants.ERR_ORDER_NOT_FOUND, "订单不存在：" + orderNo));
	}

	private void createPickTask(TOrder order) {
		TPickTask task = new TPickTask();
		task.setTaskNo(nextTaskNo());
		task.setOrderId(order.getId());
		task.setStoreId(order.getStoreId());
		task.setShortageFlag((byte) 0);
		task.setReweighDiffAmount(BigDecimal.ZERO);
		task.setNeedCustomerConfirm((byte) 0);
		task.setStatus(OmsConstants.PICK_WAIT);
		Instant now = Instant.now();
		task.setCreateTime(now);
		task.setUpdateTime(now);
		task.setIsDeleted((byte) 0);
		pickTaskRepository.save(task);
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

	private String nextOrderNo(Integer channel) {
		int channelNum = channel == null ? OmsConstants.CHANNEL_POS : channel;
		String channelCode = switch (channelNum) {
			case OmsConstants.CHANNEL_MINI -> "2";
			case 3 -> "3";
			case 4 -> "4";
			case 5 -> "5";
			default -> "1";
		};
		return channelCode + LocalDateTime.now(ZoneId.of("Asia/Shanghai")).format(ORDER_NO_FMT)
				+ String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
	}

	private String nextPickupCode() {
		return String.format("%06d", ThreadLocalRandom.current().nextInt(1000000));
	}

	private String nextTaskNo() {
		return "PK" + System.currentTimeMillis() + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
	}

	private OrderVO toVO(TOrder order) {
		OrderVO vo = new OrderVO();
		vo.setId(order.getId());
		vo.setOrderNo(order.getOrderNo());
		vo.setMemberId(order.getMemberId());
		vo.setStoreId(order.getStoreId());
		vo.setPlatformId(order.getPlatformId());
		vo.setChannel(order.getChannel());
		vo.setOrderType(order.getOrderType());
		vo.setStatus(order.getStatus());
		vo.setPayStatus(order.getPayStatus());
		vo.setGoodsAmount(order.getGoodsAmount());
		vo.setDiscountAmount(order.getDiscountAmount());
		vo.setFreightAmount(order.getFreightAmount());
		vo.setPackAmount(order.getPackAmount());
		vo.setReceivableAmount(order.getReceivableAmount());
		vo.setReceivedAmount(order.getReceivedAmount());
		vo.setMemberCouponId(order.getMemberCouponId());
		vo.setPointsUsed(order.getPointsUsed());
		vo.setPointsGained(order.getPointsGained());
		vo.setPromiseArriveTime(order.getPromiseArriveTime());
		vo.setArriveTime(order.getArriveTime());
		vo.setFinishTime(order.getFinishTime());
		vo.setExpirePayTime(order.getExpirePayTime());
		vo.setCancelReason(order.getCancelReason());
		vo.setReceiverName(order.getReceiverName());
		vo.setReceiverPhone(order.getReceiverPhone());
		vo.setReceiverAddress(order.getReceiverAddress());
		vo.setDeliveryDistanceKm(order.getDeliveryDistanceKm());
		vo.setPickupCode(order.getPickupCode());
		vo.setRemark(order.getRemark());
		vo.setItems(orderItemRepository.findByOrderId(order.getId()).stream().map(this::toItemVO).toList());
		vo.setCreateTime(order.getCreateTime());
		return vo;
	}

	private OrderItemVO toItemVO(TOrderItem item) {
		OrderItemVO vo = new OrderItemVO();
		vo.setId(item.getId());
		vo.setLineNo(item.getLineNo());
		vo.setSkuId(item.getSkuId());
		vo.setBatchId(item.getBatchId());
		vo.setProductNameSnap(item.getProductNameSnap());
		vo.setSkuCodeSnap(item.getSkuCodeSnap());
		vo.setSpecJsonSnap(item.getSpecJsonSnap());
		vo.setWeighType(item.getWeighType());
		vo.setQty(item.getQty());
		vo.setEstNetWeight(item.getEstNetWeight());
		vo.setNetWeight(item.getNetWeight());
		vo.setTareWeight(item.getTareWeight());
		vo.setUnitPrice(item.getUnitPrice());
		vo.setOriginPrice(item.getOriginPrice());
		vo.setDiscountType(item.getDiscountType());
		vo.setDiscountAmount(item.getDiscountAmount());
		vo.setPayAmount(item.getPayAmount());
		vo.setCostAmount(item.getCostAmount());
		vo.setReturnQty(item.getReturnQty());
		vo.setReturnAmount(item.getReturnAmount());
		vo.setSubStatus(item.getSubStatus());
		vo.setReplaceSkuId(item.getReplaceSkuId());
		return vo;
	}

	private OrderStatusLogVO toLogVO(TOrderStatusLog logEntry) {
		OrderStatusLogVO vo = new OrderStatusLogVO();
		vo.setId(logEntry.getId());
		vo.setOrderId(logEntry.getOrderId());
		vo.setOrderNo(logEntry.getOrderNo());
		vo.setFromStatus(logEntry.getFromStatus());
		vo.setToStatus(logEntry.getToStatus());
		vo.setEvent(logEntry.getEvent());
		vo.setOperatorType(logEntry.getOperatorType());
		vo.setOperatorId(logEntry.getOperatorId());
		vo.setRemark(logEntry.getRemark());
		vo.setCreateTime(logEntry.getCreateTime());
		return vo;
	}

}
