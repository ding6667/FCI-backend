package com.fci.oms.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.art.api.PriceCalcResultVO;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.common.trade.TradeEvent;
import com.fci.common.trade.TradeEventLine;
import com.fci.common.trade.TradeEventType;
import com.fci.crm.dto.CouponDtos.CouponRollbackCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyByInstanceCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyVO;
import com.fci.crm.dto.MemberDtos.MemberSnapshotVO;
import com.fci.fin.dto.PaymentDtos.FinRefundCmd;
import com.fci.fin.dto.PaymentDtos.PayCreateCmd;
import com.fci.fin.dto.PaymentDtos.PaymentVO;
import com.fci.fin.dto.ReconDtos.CreditUsedVO;
import com.fci.oms.constant.OmsConstants;
import com.fci.oms.dto.OrderCreateCmd;
import com.fci.oms.dto.OrderItemCmd;
import com.fci.oms.dto.OrderItemVO;
import com.fci.oms.dto.OrderStatusLogVO;
import com.fci.oms.dto.OrderVO;
import com.fci.oms.entity.TOrder;
import com.fci.oms.entity.TOrderDiscount;
import com.fci.oms.entity.TOrderItem;
import com.fci.oms.entity.TOrderStatusLog;
import com.fci.oms.entity.TPickTask;
import com.fci.oms.mq.TradeEventPublisher;
import com.fci.oms.remote.ArtRemoteClient;
import com.fci.oms.remote.CrmRemoteClient;
import com.fci.oms.remote.FinRemoteClient;
import com.fci.oms.remote.OmpRemoteClient;
import com.fci.oms.remote.StkRemoteClient;
import com.fci.oms.remote.StoreRemoteClient;
import com.fci.omp.api.dto.MappingResult;
import com.fci.omp.api.dto.PlatformResolveCmd;
import com.fci.oms.repository.OrderDiscountRepository;
import com.fci.oms.repository.OrderItemRepository;
import com.fci.oms.repository.OrderRepository;
import com.fci.oms.repository.OrderStatusLogRepository;
import com.fci.oms.repository.PickTaskRepository;
import com.fci.oms.security.OperatorContext;
import com.fci.oms.service.OrderService;
import com.fci.store.api.dto.StoreBrief;
import com.fci.stk.api.StkLockCmd;
import com.fci.stk.api.StkReleaseCmd;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 订单受理与支付流转实现（REQ-ORDER-005、UC-OMS-001、BR-15/16/17/29、C-OMS-ORCH@1）。
 *
 * <p>
 * 下单编排：STORE 门店校验 → ART 计价复核 → STK 锁批 → CRM 验券 → 落单/明细/折扣 → FIN 建支付；
 * 任一环节失败按已完成动作逆序远程补偿（rollbackCoupon、releaseByOrder），本地事务随异常回滚。
 * 支付成功/取消/超时关单在本地 CAS 后写 outbox 发布 order.paid / order.cancelled 交易事件。
 * </p>
 *
 * @author fci
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

	private static final DateTimeFormatter ORDER_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

	private static final String IDEMPOTENCY_PREFIX = "oms:order:idempotency:";

	private static final String IDEMPOTENCY_PENDING = "PENDING";

	private final OrderRepository orderRepository;

	private final OrderItemRepository orderItemRepository;

	private final OrderStatusLogRepository orderStatusLogRepository;

	private final PickTaskRepository pickTaskRepository;

	private final OrderDiscountRepository orderDiscountRepository;

	private final StoreRemoteClient storeRemoteClient;

	private final ArtRemoteClient artRemoteClient;

	private final StkRemoteClient stkRemoteClient;

	private final CrmRemoteClient crmRemoteClient;

	private final FinRemoteClient finRemoteClient;

	private final OmpRemoteClient ompRemoteClient;

	private final TradeEventPublisher tradeEventPublisher;

	private final StringRedisTemplate stringRedisTemplate;

	private final JdbcTemplate jdbcTemplate;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public String create(OrderCreateCmd cmd) {
		String idempotencyKey = resolveIdempotencyKey(cmd);
		if (StrUtil.isNotBlank(idempotencyKey)) {
			TOrder existing = orderRepository.findByIdempotencyKey(idempotencyKey).orElse(null);
			if (existing != null) {
				log.info("幂等键 {} 已存在订单 {}，直接返回原订单", idempotencyKey, existing.getOrderNo());
				return existing.getOrderNo();
			}
		}
		String redisKey = StrUtil.isBlank(idempotencyKey) ? null : IDEMPOTENCY_PREFIX + idempotencyKey;
		boolean redisClaimed = false;
		if (redisKey != null) {
			String cached = stringRedisTemplate.opsForValue().get(redisKey);
			if (StrUtil.isNotBlank(cached) && !IDEMPOTENCY_PENDING.equals(cached)) {
				return cached;
			}
			Boolean acquired = stringRedisTemplate.opsForValue()
				.setIfAbsent(redisKey, IDEMPOTENCY_PENDING, Duration.ofMinutes(10));
			if (!Boolean.TRUE.equals(acquired)) {
				String resolved = awaitOrderNo(redisKey);
				if (resolved != null) {
					return resolved;
				}
				throw new BizException(ErrorCode.COMMON_409, "相同幂等键的请求正在处理中，请稍后重试");
			}
			redisClaimed = true;
		}

		boolean stkLocked = false;
		boolean couponVerified = false;
		String couponCode = null;
		Long createdOrderId = null;
		String orderNo = null;
		try {
			Long memberId = cmd.getMemberId() == null ? 0L : cmd.getMemberId();
			StoreBrief store = storeRemoteClient.brief(cmd.getStoreId());
			if (store == null) {
				throw new BizException("ORD_001", "门店不存在或不可用：" + cmd.getStoreId());
			}
			// 门店营业状态校验：status 枚举 0-停业 1-营业 2-筹备中，仅营业态可受理下单（BR 门店可用性）
			if (store.status() != null && !Integer.valueOf(1).equals(store.status())) {
				throw new BizException("ORD_001", "门店非营业状态，暂不可下单：" + cmd.getStoreId());
			}
			validateDeliveryArea(cmd);
			Long fulfillmentWarehouseId = resolveWarehouseId(cmd.getStoreId());
			for (OrderItemCmd item : cmd.getItems()) {
				PriceCalcResultVO price = artRemoteClient.calcPrice(item.getSkuId(), cmd.getStoreId(), item.getQty(),
						memberId);
				if (price == null || Boolean.FALSE.equals(price.getSellable())) {
					throw new BizException("ART_007", "SKU 不可售：" + item.getSkuId());
				}
				if (price.getUnitPrice() != null && item.getUnitPrice() != null
						&& price.getUnitPrice().compareTo(item.getUnitPrice()) != 0) {
					throw new BizException("ART_007", "行计价复核不一致：sku=" + item.getSkuId() + "，商品域="
							+ price.getUnitPrice() + "，快照=" + item.getUnitPrice());
				}
			}

			orderNo = nextOrderNo(cmd.getChannel());
			checkMemberDiscount(memberId, cmd);
			checkChannelCredit(cmd);
			resolvePlatformMapping(cmd);

			// 先落单再锁库：库存锁定记录需回填 orderId，支付扣减、取消释放与订单支付事件均按 orderId 关联
			TOrder order = persistOrder(cmd, orderNo, memberId, idempotencyKey, fulfillmentWarehouseId);
			createdOrderId = order.getId();

			for (OrderItemCmd item : cmd.getItems()) {
				StkLockCmd lockCmd = new StkLockCmd();
				lockCmd.setSkuId(item.getSkuId());
				lockCmd.setStoreId(cmd.getStoreId());
				lockCmd.setQty(item.getQty());
				lockCmd.setOrderId(order.getId());
				lockCmd.setOrderNo(orderNo);
				stkRemoteClient.lockBatch(lockCmd);
				stkLocked = true;
			}

			// 入参携带会员券实例ID时，按券实例（memberCouponId）校验并锁定占用，异常降级不阻断下单。
			if (cmd.getMemberCouponId() != null && cmd.getMemberCouponId() > 0) {
				try {
					CouponVerifyByInstanceCmd verifyCmd = new CouponVerifyByInstanceCmd();
					verifyCmd.setMemberCouponId(cmd.getMemberCouponId());
					verifyCmd.setMemberId(memberId);
					verifyCmd.setOrderAmount(calcReceivable(cmd));
					verifyCmd.setChannel(resolveChannelCode(cmd.getChannel()));
					// BUG-4：携带会员价/活动价/临期折价的行视为已参与活动，不可叠加券须被拒绝
					verifyCmd.setPromoApplied(hasPromoApplied(cmd.getItems()));
					CouponVerifyVO verifyVO = crmRemoteClient.verifyCouponByInstance(verifyCmd);
					if (verifyVO != null) {
						couponVerified = true;
						couponCode = verifyVO.getCouponCode();
						log.info("订单 {} 券实例核销锁定成功 memberCouponId={} 抵扣={}", orderNo, cmd.getMemberCouponId(),
								verifyVO.getDiscountAmount());
					}
				}
				catch (Exception ex) {
					log.warn("订单 {} 券实例核销校验失败，降级跳过 memberCouponId={}", orderNo, cmd.getMemberCouponId(), ex);
				}
			}

			PayCreateCmd payCmd = new PayCreateCmd();
			payCmd.setOrderId(order.getId());
			payCmd.setPayChannel(resolvePayChannel(cmd.getChannel()));
			payCmd.setPayAmount(order.getReceivableAmount());
			payCmd.setStoreId(order.getStoreId());
			payCmd.setMemberId(memberId);
			PaymentVO payVO = finRemoteClient.createPayment(payCmd);
			if (payVO != null) {
				log.info("订单 {} 建支付单成功 payNo={}", orderNo, payVO.getPayNo());
			}

			if (redisKey != null) {
				stringRedisTemplate.opsForValue().set(redisKey, orderNo, Duration.ofMinutes(30));
			}
			return orderNo;
		}
		catch (RuntimeException ex) {
			compensate(orderNo, createdOrderId, stkLocked, couponVerified, couponCode);
			if (redisClaimed) {
				stringRedisTemplate.delete(redisKey);
			}
			throw ex;
		}
	}

	/**
	 * 行优惠类型任一为会员价(1)/活动价(2)/临期折价(5) 即视为已参与活动（与顾客端试算 promoApplied 口径一致）。
	 */
	private boolean hasPromoApplied(List<OrderItemCmd> items) {
		if (items == null) {
			return false;
		}
		for (OrderItemCmd item : items) {
			Integer type = item.getDiscountType();
			if (type != null && (type == 1 || type == 2 || type == 5)) {
				return true;
			}
		}
		return false;
	}

	@Override
	public BigDecimal calcReceivable(OrderCreateCmd cmd) {
		if (cmd == null || cmd.getItems() == null) {
			return BigDecimal.ZERO;
		}
		BigDecimal goodsAmount = BigDecimal.ZERO;
		BigDecimal discountAmount = BigDecimal.ZERO;
		for (OrderItemCmd item : cmd.getItems()) {
			goodsAmount = goodsAmount
				.add(item.getPayAmount() == null ? BigDecimal.ZERO : item.getPayAmount());
			discountAmount = discountAmount
				.add(item.getDiscountAmount() == null ? BigDecimal.ZERO : item.getDiscountAmount());
		}
		BigDecimal freight = cmd.getFreightAmount() == null ? BigDecimal.ZERO : cmd.getFreightAmount();
		BigDecimal pack = cmd.getPackAmount() == null ? BigDecimal.ZERO : cmd.getPackAmount();
		return goodsAmount.add(freight).add(pack).subtract(discountAmount);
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
		publishPaidEvent(order, payNo, amount);
		confirmCouponOnPaid(order);
	}

	/**
	 * 支付成功确认券核销（1→2）：订单仅持有 memberCouponId，按券实例调 CRM 确认。
	 * 券确认失败（未锁定/已确认/CRM 不可达）仅告警，不影响订单已支付结果与库存/积分主链。
	 */
	private void confirmCouponOnPaid(TOrder order) {
		if (order.getMemberCouponId() == null || order.getMemberCouponId() <= 0) {
			return;
		}
		try {
			crmRemoteClient.confirmCouponByInstance(order.getMemberCouponId(), order.getId());
			log.info("订单 {} 支付成功确认券 memberCouponId={}", order.getOrderNo(), order.getMemberCouponId());
		}
		catch (Exception ex) {
			log.warn("订单 {} 支付成功确认券失败（券未锁定或已确认/CRM 不可达），memberCouponId={}", order.getOrderNo(),
					order.getMemberCouponId(), ex);
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void cancel(String orderNo, String reason) {
		TOrder order = requirePo(orderNo);
		Instant now = Instant.now();
		int updated = orderRepository.casStatus(order.getId(), OmsConstants.ORDER_UNPAID,
				OmsConstants.ORDER_CANCELLED, now);
		if (updated == 0) {
			throw new BizException(OmsConstants.ERR_ORDER_STATUS_INVALID, "仅待支付订单可取消");
		}
		order.setStatus(OmsConstants.ORDER_CANCELLED);
		order.setCancelReason(reason);
		order.setUpdateTime(now);
		orderRepository.save(order);
		appendLog(order, OmsConstants.ORDER_UNPAID, OmsConstants.ORDER_CANCELLED, "CANCEL", (byte) 1,
				OperatorContext.currentEmpId(), reason);
		publishCancelledEvent(order, reason);
		refundIfNeeded(order, reason);
	}

	@Override
	@Scheduled(fixedDelay = 60_000, initialDelay = 30_000)
	@Transactional(rollbackFor = Exception.class)
	public int timeoutClose() {
		List<TOrder> expired = orderRepository.findByStatusAndExpirePayTimeBefore(OmsConstants.ORDER_UNPAID,
				Instant.now());
		String reason = "支付超时自动关单（BR-16）";
		int closed = 0;
		for (TOrder order : expired) {
			Instant now = Instant.now();
			int updated = orderRepository.casStatus(order.getId(), OmsConstants.ORDER_UNPAID,
					OmsConstants.ORDER_CANCELLED, now);
			if (updated == 0) {
				continue;
			}
			order.setStatus(OmsConstants.ORDER_CANCELLED);
			order.setCancelReason(reason);
			order.setUpdateTime(now);
			orderRepository.save(order);
			appendLog(order, OmsConstants.ORDER_UNPAID, OmsConstants.ORDER_CANCELLED, "TIMEOUT_CLOSE", (byte) 3, null,
					null);
			publishCancelledEvent(order, reason);
			refundIfNeeded(order, reason);
			closed++;
		}
		if (closed > 0) {
			log.info("支付超时关单 {} 笔", closed);
		}
		return closed;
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
		OrderVO vo = toVO(requirePo(orderNo));
		aggregatePayment(vo);
		return vo;
	}

	@Override
	public OrderVO getById(Long orderId) {
		OrderVO vo = toVO(requireOrder(orderId));
		aggregatePayment(vo);
		return vo;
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

	/**
	 * 下单履约方式校验：即时配送需落在门店配送范围内，超范围阻断下单。
	 */
	private void validateDeliveryArea(OrderCreateCmd cmd) {
		if (cmd.getOrderType() == null || cmd.getOrderType() != OmsConstants.ORDER_TYPE_DELIVERY) {
			return;
		}
		List<java.util.Map<String, Object>> areas = jdbcTemplate.queryForList(
				"SELECT radius_km FROM omp_delivery_area WHERE store_id=? AND status=1", cmd.getStoreId());
		if (areas.isEmpty()) {
			throw new BizException("ORD_004", "当前门店未配置配送范围，不能下配送单");
		}
		if (cmd.getDeliveryDistanceKm() != null) {
			boolean covered = areas.stream().anyMatch(row -> row.get("radius_km") != null
					&& new BigDecimal(String.valueOf(row.get("radius_km")))
						.compareTo(cmd.getDeliveryDistanceKm()) >= 0);
			if (!covered) {
				throw new BizException("ORD_004", "配送地址超出门店配送范围");
			}
		}
	}

	/**
	 * 按履约路由策略解析门店/中心仓，未配置时默认门店直发（仓ID=门店ID）。
	 */
	private Long resolveWarehouseId(Long storeId) {
		List<java.util.Map<String, Object>> policies = jdbcTemplate.queryForList(
				"SELECT warehouse_id FROM oms_fulfillment_policy WHERE store_id=? AND status=1 "
						+ "ORDER BY priority LIMIT 1", storeId);
		if (policies.isEmpty() || policies.get(0).get("warehouse_id") == null) {
			return storeId;
		}
		return Long.valueOf(String.valueOf(policies.get(0).get("warehouse_id")));
	}

	private TOrder persistOrder(OrderCreateCmd cmd, String orderNo, Long memberId, String idempotencyKey, Long fulfillmentWarehouseId) {
		Instant now = Instant.now();
		BigDecimal goodsAmount = BigDecimal.ZERO;
		BigDecimal discountAmount = BigDecimal.ZERO;
		for (OrderItemCmd item : cmd.getItems()) {
			goodsAmount = goodsAmount
				.add(item.getPayAmount() == null ? BigDecimal.ZERO : item.getPayAmount());
			discountAmount = discountAmount
				.add(item.getDiscountAmount() == null ? BigDecimal.ZERO : item.getDiscountAmount());
		}
		BigDecimal freight = cmd.getFreightAmount() == null ? BigDecimal.ZERO : cmd.getFreightAmount();
		BigDecimal pack = cmd.getPackAmount() == null ? BigDecimal.ZERO : cmd.getPackAmount();
		BigDecimal receivable = calcReceivable(cmd);
		if (receivable.compareTo(BigDecimal.ZERO) < 0) {
			throw new BizException(ErrorCode.COMMON_400, "应收金额不能为负");
		}

		TOrder order = new TOrder();
		order.setOrderNo(orderNo);
		order.setMemberId(memberId);
		order.setStoreId(cmd.getStoreId());
		order.setPlatformId(cmd.getPlatformId() == null ? 0L : cmd.getPlatformId());
		order.setFulfillmentWarehouseId(fulfillmentWarehouseId);
		order.setChannel(cmd.getChannel().byteValue());
		order.setOrderType(cmd.getOrderType() == null ? OmsConstants.ORDER_TYPE_DELIVERY : cmd.getOrderType().byteValue());
		order.setStatus(OmsConstants.ORDER_UNPAID);
		order.setPayStatus(OmsConstants.PAY_UNPAID);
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
		order.setIdempotencyKey(StrUtil.blankToDefault(idempotencyKey, null));
		order.setInvoiceStatus((byte) 0);
		order.setVersion(0);
		order.setCreateTime(now);
		order.setUpdateTime(now);
		order.setIsDeleted((byte) 0);
		orderRepository.save(order);
		if (order.getId() == null) {
			// 兜底：个别环境下 IDENTITY 主键回填时机不稳定，这里强制 flush 并回查，保证明细能拿到 orderId
			log.warn("persistOrder 主键未回填，flush 回查 orderNo={}", orderNo);
			orderRepository.flush();
			if (order.getId() == null) {
				final String no = orderNo;
				order = orderRepository.findByOrderNo(no).orElse(order);
			}
			log.warn("persistOrder 回查后 orderId={}", order.getId());
		}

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

		persistDiscounts(cmd, order, now);
		appendLog(order, null, order.getStatus(), "CREATE", (byte) 1, OperatorContext.currentEmpId(), null);
		return order;
	}

	private void persistDiscounts(OrderCreateCmd cmd, TOrder order, Instant now) {
		int discountSeq = 0;
		for (OrderItemCmd item : cmd.getItems()) {
			BigDecimal discount = item.getDiscountAmount() == null ? BigDecimal.ZERO : item.getDiscountAmount();
			if (discount.compareTo(BigDecimal.ZERO) <= 0) {
				continue;
			}
			TOrderDiscount row = new TOrderDiscount();
			row.setOrderId(order.getId());
			row.setDiscountSeq(++discountSeq);
			row.setDiscountType(item.getDiscountType() == null ? (byte) 0 : item.getDiscountType().byteValue());
			row.setRefNo(order.getOrderNo());
			row.setBaseAmount((item.getPayAmount() == null ? BigDecimal.ZERO : item.getPayAmount()).add(discount));
			row.setDiscountAmount(discount);
			row.setPriority((byte) 1);
			row.setStackFlag((byte) 0);
			row.setRejectedFlag((byte) 0);
			row.setCreateTime(now);
			row.setUpdateTime(now);
			row.setIsDeleted((byte) 0);
			orderDiscountRepository.save(row);
		}
	}

	private void checkMemberDiscount(Long memberId, OrderCreateCmd cmd) {
		if (memberId == null || memberId <= 0 || cmd.getItems() == null) {
			return;
		}
		try {
			MemberSnapshotVO snapshot = crmRemoteClient.snapshot(memberId);
			if (snapshot == null || snapshot.getDiscountRate() == null) {
				return;
			}
			BigDecimal rate = snapshot.getDiscountRate();
			for (OrderItemCmd item : cmd.getItems()) {
				if (item.getOriginPrice() != null && item.getUnitPrice() != null
						&& item.getOriginPrice().compareTo(BigDecimal.ZERO) > 0) {
					BigDecimal expected = item.getOriginPrice()
						.multiply(rate)
						.setScale(2, RoundingMode.HALF_UP);
					if (item.getUnitPrice().compareTo(expected) > 0) {
						log.warn("订单计价复核：会员 {} 等级折扣率 {}，SKU {} 成交单价 {} 高于应享折后价 {}", memberId,
								rate, item.getSkuId(), item.getUnitPrice(), expected);
					}
				}
			}
		}
		catch (Exception ex) {
			log.warn("会员快照获取失败，跳过会员折扣复核 memberId={}", memberId, ex);
		}
	}

	private void checkChannelCredit(OrderCreateCmd cmd) {
		try {
			String channelCode = resolveChannelCode(cmd.getChannel());
			CreditUsedVO credit = finRemoteClient.creditUsed(channelCode);
			if (credit != null) {
				log.info("渠道 {} 挂账额度已用 {}，统计窗口 {} 天", channelCode, credit.getUsedAmount(),
						credit.getWindowDays());
			}
		}
		catch (Exception ex) {
			log.warn("渠道挂账额度查询失败，跳过信用额度校验 channel={}", cmd.getChannel(), ex);
		}
	}

	private String resolveChannelCode(Integer channel) {
		if (channel == null) {
			return "POS";
		}
		return switch (channel.intValue()) {
			case OmsConstants.CHANNEL_MINI -> "MINI";
			case 3 -> "MEITUAN";
			case 4 -> "ELEME";
			case 5 -> "DOUYIN";
			default -> "POS";
		};
	}

	private void resolvePlatformMapping(OrderCreateCmd cmd) {
		Integer channel = cmd.getChannel();
		if (cmd.getPlatformId() == null || cmd.getPlatformId() <= 0 || channel == null || channel < 3
				|| cmd.getItems() == null || cmd.getItems().isEmpty()) {
			return;
		}
		try {
			OrderItemCmd first = cmd.getItems().get(0);
			PlatformResolveCmd resolveCmd = new PlatformResolveCmd();
			resolveCmd.setPlatformId(cmd.getPlatformId());
			resolveCmd.setPlatformSkuId(first.getSkuCodeSnap());
			resolveCmd.setStoreId(cmd.getStoreId());
			resolveCmd.setPlatformPrice(first.getUnitPrice());
			MappingResult result = ompRemoteClient.resolve(resolveCmd);
			if (result != null) {
				log.info("平台来单映射：platformSkuId={} → skuId={}，价差={}，映射状态={}", resolveCmd.getPlatformSkuId(),
						result.getSkuId(), result.getDiffAmount(), result.getMappingStatus());
			}
		}
		catch (Exception ex) {
			log.warn("平台来单映射解析失败（OMP 可能不在线），跳过映射 platformId={}", cmd.getPlatformId(), ex);
		}
	}

	private void refundIfNeeded(TOrder order, String reason) {
		if (order == null || StrUtil.isBlank(order.getOrderNo())) {
			return;
		}
		try {
			PaymentVO payment = finRemoteClient.getPayment(order.getOrderNo());
			if (payment == null) {
				log.info("订单 {} 无支付流水，跳过退款", order.getOrderNo());
				return;
			}
			BigDecimal payAmount = payment.getPayAmount() == null ? BigDecimal.ZERO : payment.getPayAmount();
			BigDecimal refunded = payment.getRefundAmount() == null ? BigDecimal.ZERO : payment.getRefundAmount();
			BigDecimal refundable = payAmount.subtract(refunded);
			if (refundable.compareTo(BigDecimal.ZERO) <= 0) {
				log.info("订单 {} 无可退金额（已收 {}，已退 {}），跳过退款", order.getOrderNo(), payAmount, refunded);
				return;
			}
			FinRefundCmd refundCmd = new FinRefundCmd();
			refundCmd.setPayNo(payment.getPayNo());
			refundCmd.setAmount(refundable);
			refundCmd.setIdempotentKey("CLOSE-" + order.getOrderNo());
			String refundNo = finRemoteClient.refund(refundCmd);
			log.info("订单 {} 关单退款成功 refundNo={}，金额={}", order.getOrderNo(), refundNo, refundable);
		}
		catch (Exception ex) {
			log.warn("订单 {} 关单退款失败，降级跳过：{}", order.getOrderNo(), reason, ex);
		}
	}

	private void aggregatePayment(OrderVO vo) {
		if (vo == null || StrUtil.isBlank(vo.getOrderNo())) {
			return;
		}
		try {
			PaymentVO payment = finRemoteClient.getPayment(vo.getOrderNo());
			if (payment != null) {
				log.info("订单 {} 聚合支付信息：payNo={}，payStatus={}，已收={}，已退={}", vo.getOrderNo(),
						payment.getPayNo(), payment.getPayStatus(), payment.getPayAmount(), payment.getRefundAmount());
			}
		}
		catch (Exception ex) {
			log.warn("订单 {} 聚合支付信息失败，降级返回订单本地信息", vo.getOrderNo(), ex);
		}
	}

	private void compensate(String orderNo, Long orderId, boolean stkLocked, boolean couponVerified,
			String couponCode) {
		if (couponVerified && StrUtil.isNotBlank(couponCode)) {
			try {
				CouponRollbackCmd rollback = new CouponRollbackCmd();
				rollback.setCouponCode(couponCode);
				rollback.setOrderId(orderId == null ? 0L : orderId);
				rollback.setFullRefund(Boolean.TRUE);
				rollback.setReason("下单失败补偿退券");
				crmRemoteClient.rollbackCoupon(rollback);
			}
			catch (RuntimeException ex) {
				log.error("下单失败补偿退券异常 orderNo={}", orderNo, ex);
			}
		}
		if (stkLocked && StrUtil.isNotBlank(orderNo)) {
			try {
				StkReleaseCmd release = new StkReleaseCmd();
				release.setOrderId(orderId);
				release.setOrderNo(orderNo);
				release.setReason("下单失败补偿释放库存");
				stkRemoteClient.releaseByOrder(release);
			}
			catch (RuntimeException ex) {
				log.error("下单失败补偿释放库存异常 orderNo={}", orderNo, ex);
			}
		}
	}

	private void publishPaidEvent(TOrder order, String payNo, BigDecimal amount) {
		TradeEvent event = new TradeEvent();
		event.setEventId(order.getOrderNo() + ":PAID");
		event.setOrderNo(order.getOrderNo());
		event.setStoreId(order.getStoreId());
		event.setMemberId(order.getMemberId());
		event.setLines(toEventLines(order.getId()));
		event.setPayNo(payNo);
		event.setAmount(amount);
		event.setOccurredAt(LocalDateTime.now());
		tradeEventPublisher.publish(event, "ORDER_PAID", TradeEventType.ORDER_PAID);
	}

	private void publishCancelledEvent(TOrder order, String reason) {
		TradeEvent event = new TradeEvent();
		event.setEventId(order.getOrderNo() + ":CANCELLED");
		event.setOrderNo(order.getOrderNo());
		event.setStoreId(order.getStoreId());
		event.setMemberId(order.getMemberId());
		event.setLines(toEventLines(order.getId()));
		event.setReason(reason);
		event.setOccurredAt(LocalDateTime.now());
		tradeEventPublisher.publish(event, "ORDER_CANCELLED", TradeEventType.ORDER_CANCELLED);
	}

	private List<TradeEventLine> toEventLines(Long orderId) {
		return orderItemRepository.findByOrderId(orderId).stream().map(item -> {
			TradeEventLine line = new TradeEventLine();
			line.setSkuId(item.getSkuId());
			line.setQty(item.getQty() == null ? null : item.getQty().intValue());
			return line;
		}).toList();
	}

	private Integer resolvePayChannel(Integer orderChannel) {
		if (orderChannel == null) {
			return 2;
		}
		return switch (orderChannel.intValue()) {
			case OmsConstants.CHANNEL_POS -> 1;
			case OmsConstants.CHANNEL_MINI -> 2;
			case 3, 4, 5 -> 5;
			default -> 2;
		};
	}

	private String resolveIdempotencyKey(OrderCreateCmd cmd) {
		if (cmd != null && StrUtil.isNotBlank(cmd.getIdempotencyKey())) {
			return cmd.getIdempotencyKey();
		}
		return currentIdempotencyKey();
	}

	private String currentIdempotencyKey() {
		RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
		if (attributes instanceof ServletRequestAttributes servletAttributes) {
			return servletAttributes.getRequest().getHeader("Idempotency-Key");
		}
		return null;
	}

	private String awaitOrderNo(String redisKey) {
		for (int i = 0; i < 20; i++) {
			try {
				Thread.sleep(100);
			}
			catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				return null;
			}
			String cached = stringRedisTemplate.opsForValue().get(redisKey);
			if (StrUtil.isNotBlank(cached) && !IDEMPOTENCY_PENDING.equals(cached)) {
				return cached;
			}
		}
		return null;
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
