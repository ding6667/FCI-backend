package com.fci.oms.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fci.art.api.PriceCalcResultVO;
import com.fci.art.api.RemoteArtService;
import com.fci.art.api.SkuDetailVO;
import com.fci.common.api.ApiResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.crm.dto.CouponDtos.CouponVerifyByInstanceCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyVO;
import com.fci.crm.dto.MallDtos.CouponOptionVO;
import com.fci.crm.dto.MallDtos.MemberAddressVO;
import com.fci.crm.dto.MallDtos.MemberBriefVO;
import com.fci.fin.dto.PaymentDtos.PaymentVO;
import com.fci.oms.dto.OrderCreateCmd;
import com.fci.oms.dto.OrderItemCmd;
import com.fci.oms.dto.OrderVO;
import com.fci.oms.dto.mall.MallOrderDtos.CheckoutItemCmd;
import com.fci.oms.dto.mall.MallOrderDtos.CheckoutPreviewCmd;
import com.fci.oms.dto.mall.MallOrderDtos.CheckoutPreviewVO;
import com.fci.oms.dto.mall.MallOrderDtos.CheckoutSubmitCmd;
import com.fci.oms.dto.mall.MallOrderDtos.CouponSelection;
import com.fci.oms.dto.mall.MallOrderDtos.EtaVO;
import com.fci.oms.dto.mall.MallOrderDtos.MallSubmitVO;
import com.fci.oms.dto.mall.MallOrderDtos.PreviewAddressVO;
import com.fci.oms.dto.mall.MallOrderDtos.PreviewGroupVO;
import com.fci.oms.dto.mall.MallOrderDtos.PreviewItemVO;
import com.fci.oms.dto.mall.MallOrderDtos.SubmitOrderVO;
import com.fci.oms.remote.CrmRemoteClient;
import com.fci.oms.remote.FinRemoteClient;
import com.fci.oms.service.OrderService;
import com.fci.store.api.dto.StoreMallBrief;
import com.fci.store.api.service.RemoteStoreService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 顾客端结算：试算（M1）与提交（M2）。
 *
 * <p>试算只读（不锁券不锁库）；提交按门店拆单，逐店调用 {@link OrderService#create(OrderCreateCmd)}，
 * 任一门店失败则取消已建订单并解锁优惠券（补偿）。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MallCheckoutService {

	public static final String CHANNEL_MINI = "MINI";

	private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

	private static final int REMARK_MAX = 255;

	private final RemoteStoreService remoteStoreService;

	private final RemoteArtService remoteArtService;

	private final CrmRemoteClient crmRemoteClient;

	private final FinRemoteClient finRemoteClient;

	private final OrderService orderService;

	private final JdbcTemplate jdbcTemplate;

	private final StringRedisTemplate stringRedisTemplate;

	private final ObjectMapper objectMapper;

	/* ==================== M1 试算 ==================== */

	public CheckoutPreviewVO preview(long memberId, CheckoutPreviewCmd cmd) {
		if (cmd == null || cmd.getItems() == null || cmd.getItems().isEmpty()) {
			throw new BizException(ErrorCode.COMMON_400, "请至少选择一件商品");
		}
		int fulfillment = cmd.getFulfillment() == null ? 1 : cmd.getFulfillment();
		if (fulfillment != 1 && fulfillment != 2) {
			throw new BizException(ErrorCode.COMMON_400, "履约方式仅支持 1-配送 / 2-自提");
		}

		// 同 (storeId, skuId) 合并数量
		Map<String, CheckoutItemCmd> merged = new LinkedHashMap<>();
		for (CheckoutItemCmd it : cmd.getItems()) {
			if (it == null || it.getSkuId() == null || it.getStoreId() == null) {
				throw new BizException(ErrorCode.COMMON_400, "结算商品缺少 skuId / storeId");
			}
			BigDecimal qty = it.getQty() == null ? BigDecimal.ZERO : it.getQty();
			if (qty.signum() <= 0) {
				throw new BizException(ErrorCode.COMMON_400, "商品数量必须大于 0");
			}
			String key = it.getStoreId() + ":" + it.getSkuId();
			CheckoutItemCmd exist = merged.get(key);
			if (exist == null) {
				CheckoutItemCmd copy = new CheckoutItemCmd();
				copy.setSkuId(it.getSkuId());
				copy.setStoreId(it.getStoreId());
				copy.setQty(qty);
				merged.put(key, copy);
			}
			else {
				exist.setQty(exist.getQty().add(qty));
			}
		}
		Map<Long, List<CheckoutItemCmd>> byStore = new LinkedHashMap<>();
		for (CheckoutItemCmd it : merged.values()) {
			byStore.computeIfAbsent(it.getStoreId(), k -> new ArrayList<>()).add(it);
		}

		List<PreviewGroupVO> groups = new ArrayList<>();
		List<String> pickupOnlyStoreNames = new ArrayList<>();
		boolean hasDelivery = false;
		boolean promoApplied = false;
		Integer maxPromiseMinutes = null;
		BigDecimal subtotalTotal = BigDecimal.ZERO;
		BigDecimal savingTotal = BigDecimal.ZERO;
		BigDecimal promoSavingTotal = BigDecimal.ZERO;
		BigDecimal afterMemberTotal = BigDecimal.ZERO;
		BigDecimal deliveryFeeTotal = BigDecimal.ZERO;

		for (Map.Entry<Long, List<CheckoutItemCmd>> entry : byStore.entrySet()) {
			Long storeId = entry.getKey();
			StoreMallBrief store = storeBrief(storeId);
			if (store == null || !Integer.valueOf(1).equals(store.status())) {
				throw new BizException("ORD_001", "门店不存在或未营业");
			}
			boolean pickupOnly = !Boolean.TRUE.equals(store.supportsDelivery());
			if (fulfillment == 2 && !Boolean.TRUE.equals(store.supportsPickup())) {
				throw new BizException(ErrorCode.COMMON_400, "该门店不支持到店自提");
			}
			boolean groupHasDelivery = fulfillment == 1 && !pickupOnly;
			Map<String, Object> area = null;
			// 仅自提门店（supportsDelivery=false）的组不论整单履约方式如何，都按「自提」履约，不参与配送费/起送判断
			if (groupHasDelivery) {
				area = deliveryArea(storeId);
				if (area == null) {
					throw new BizException("OMP_006", "该地址超出配送范围，可改为自提");
				}
			}
			if (groupHasDelivery) {
				hasDelivery = true;
			}
			else if (pickupOnly) {
				pickupOnlyStoreNames.add(store.storeName());
			}

			PreviewGroupVO g = new PreviewGroupVO();
			g.setStoreId(storeId);
			g.setStoreName(store.storeName());
			g.setPickupOnly(pickupOnly);
			g.setFulfillmentText(groupHasDelivery ? "配送" : "自提");
			List<PreviewItemVO> items = new ArrayList<>();
			BigDecimal gSubtotal = BigDecimal.ZERO;
			BigDecimal gSaving = BigDecimal.ZERO;
			BigDecimal gPromoSaving = BigDecimal.ZERO;
			for (CheckoutItemCmd it : entry.getValue()) {
				SkuDetailVO sku = artDetail(it.getSkuId());
				String name = sku == null || sku.getProductName() == null ? "商品" : sku.getProductName();
				if (sku == null) {
					throw new BizException("ORD_001", "「" + name + "」已下架，请移除");
				}
				PriceCalcResultVO price = requirePrice(it.getSkuId(), storeId, memberId, name);
				BigDecimal sellable = sellableQty(it.getSkuId(), storeId);
				if (it.getQty().compareTo(sellable) > 0) {
					throw new BizException("ORD_002", "「" + name + "」库存不足，请调整数量");
				}
				boolean loose = sku.getWeighType() != null && sku.getWeighType() == 1;
				BigDecimal factor = loose ? it.getQty().divide(new BigDecimal("0.5"), 6, RoundingMode.HALF_UP) : it.getQty();
				BigDecimal listPrice = sku.getPrice() == null ? BigDecimal.ZERO : sku.getPrice();
				BigDecimal dealPrice = price.getUnitPrice() == null ? listPrice : price.getUnitPrice();
				int priceType = mapPriceType(price.getDiscountType());
				BigDecimal originalLineAmount = round2(listPrice.multiply(factor));
				BigDecimal lineAmount = round2(dealPrice.multiply(factor));
				BigDecimal lineSaving = priceType == 1 ? round2(listPrice.subtract(dealPrice).multiply(factor)) : BigDecimal.ZERO;
				// 临期特价(5)/活动价(2)低于原价的差额：不计入会员价优惠，但计入 "promoSaving"，成交金额以 dealPrice 为准
				BigDecimal linePromoSaving = (priceType == 2 || priceType == 5)
						? round2(listPrice.subtract(dealPrice).max(BigDecimal.ZERO).multiply(factor)) : BigDecimal.ZERO;
				if (priceType == 1 || priceType == 2 || priceType == 5) {
					promoApplied = true;
				}
				PreviewItemVO item = new PreviewItemVO();
				item.setSkuId(it.getSkuId());
				item.setName(name);
				item.setImageUrl(sku.getMainImageUrl());
				item.setSpec(specOf(sku));
				item.setUnit(sku.getSaleUnit());
				item.setLoose(loose);
				item.setQty(it.getQty());
				item.setListPrice(round2(listPrice));
				item.setDealPrice(round2(dealPrice));
				item.setDealPriceType(priceType);
				item.setNearExpiry(priceType == 5);
				item.setOriginalLineAmount(originalLineAmount);
				item.setLineSaving(lineSaving);
				item.setLinePromoSaving(linePromoSaving);
				item.setLineAmount(lineAmount);
				items.add(item);
				gSubtotal = gSubtotal.add(originalLineAmount);
				gSaving = gSaving.add(lineSaving);
				gPromoSaving = gPromoSaving.add(linePromoSaving);
			}
			g.setItems(items);
			g.setSubtotal(round2(gSubtotal));
			g.setSaving(round2(gSaving));
			g.setPromoSaving(round2(gPromoSaving));
			BigDecimal afterMember = round2(gSubtotal.subtract(gSaving).subtract(gPromoSaving));
			g.setAfterMember(afterMember);

			BigDecimal deliveryFee = BigDecimal.ZERO;
			if (groupHasDelivery) {
				BigDecimal fee = decimal(area.get("delivery_fee"));
				BigDecimal freeThreshold = area.get("free_threshold") == null ? null : decimal(area.get("free_threshold"));
				deliveryFee = freeThreshold != null && afterMember.compareTo(freeThreshold) >= 0 ? BigDecimal.ZERO : fee;
				int promise = area.get("promise_minutes") == null ? 45 : ((Number) area.get("promise_minutes")).intValue();
				maxPromiseMinutes = maxPromiseMinutes == null ? promise : Math.max(maxPromiseMinutes, promise);
			}
			g.setDeliveryFee(round2(deliveryFee));
			g.setAfterFee(round2(afterMember.add(deliveryFee)));
			g.setCouponAllocated(BigDecimal.ZERO);
			g.setPayable(g.getAfterFee());

			groups.add(g);
			subtotalTotal = subtotalTotal.add(gSubtotal);
			savingTotal = savingTotal.add(gSaving);
			promoSavingTotal = promoSavingTotal.add(gPromoSaving);
			afterMemberTotal = afterMemberTotal.add(afterMember);
			deliveryFeeTotal = deliveryFeeTotal.add(deliveryFee);
		}
		subtotalTotal = round2(subtotalTotal);
		savingTotal = round2(savingTotal);
		promoSavingTotal = round2(promoSavingTotal);
		afterMemberTotal = round2(afterMemberTotal);
		deliveryFeeTotal = round2(deliveryFeeTotal);

		// 整单券：有效期内的未使用券 + 可用标记（口径唯一在 CRM）
		List<CouponOptionVO> options = crmOptions(memberId, afterMemberTotal, promoApplied);
		BigDecimal couponDiscount = BigDecimal.ZERO;
		CouponSelection selected = null;
		String rejectedReason = null;
		if (cmd.getMemberCouponId() != null) {
			CouponOptionVO hit = options.stream()
				.filter(o -> cmd.getMemberCouponId().equals(o.getMemberCouponId()))
				.findFirst()
				.orElse(null);
			if (hit == null) {
				throw new BizException(ErrorCode.COMMON_400, "优惠券不存在或已失效");
			}
			if (Boolean.TRUE.equals(hit.getUsable())) {
				couponDiscount = round2(hit.getDiscountAmount() == null ? BigDecimal.ZERO : hit.getDiscountAmount())
					.min(afterMemberTotal);
				selected = new CouponSelection();
				selected.setMemberCouponId(hit.getMemberCouponId());
				selected.setCouponName(hit.getCouponName());
				selected.setDiscountAmount(couponDiscount);
			}
			else {
				rejectedReason = hit.getReason();
			}
		}
		// 抵扣归入 afterMember 最大的组（并列取首）
		if (couponDiscount.signum() > 0 && !groups.isEmpty()) {
			PreviewGroupVO target = groups.get(0);
			for (PreviewGroupVO g : groups) {
				if (g.getAfterMember().compareTo(target.getAfterMember()) > 0) {
					target = g;
				}
			}
			target.setCouponAllocated(couponDiscount);
		}
		BigDecimal totalPayable = BigDecimal.ZERO;
		for (PreviewGroupVO g : groups) {
			g.setPayable(round2(g.getAfterFee().subtract(g.getCouponAllocated()).max(BigDecimal.ZERO)));
			totalPayable = totalPayable.add(g.getPayable());
		}
		totalPayable = round2(totalPayable);

		MemberBriefVO brief = null;
		try {
			brief = crmRemoteClient.memberBrief(memberId);
		}
		catch (RuntimeException e) {
			log.warn("试算读取会员简报失败 memberId={}", memberId, e);
		}

		CheckoutPreviewVO vo = new CheckoutPreviewVO();
		vo.setFulfillment(fulfillment);
		vo.setHasDelivery(hasDelivery);
		vo.setSplit(groups.size() > 1);
		vo.setStoreCount(groups.size());
		vo.setPickupOnlyStoreNames(pickupOnlyStoreNames);
		vo.setGroups(groups);
		vo.setSubtotal(subtotalTotal);
		vo.setSaving(savingTotal);
		vo.setPromoSaving(promoSavingTotal);
		vo.setCouponDiscount(couponDiscount);
		vo.setDeliveryFee(deliveryFeeTotal);
		vo.setTotalPayable(totalPayable);
		vo.setTotalSaved(round2(savingTotal.add(promoSavingTotal).add(couponDiscount)));
		vo.setMemberLevelName(brief == null ? "会员" : brief.getLevelName());
		vo.setPointsRate(brief == null || brief.getPointsRate() == null ? BigDecimal.ONE : brief.getPointsRate());
		vo.setPromoApplied(promoApplied);
		vo.setAfterMemberTotal(afterMemberTotal);
		vo.setCoupon(selected);
		vo.setCouponRejectedReason(rejectedReason);
		vo.setAvailableCoupons(options);
		vo.setUsableCouponCount((int) options.stream().filter(o -> Boolean.TRUE.equals(o.getUsable())).count());
		EtaVO eta = new EtaVO();
		int deliveryMinutes = maxPromiseMinutes == null ? 45 : maxPromiseMinutes;
		eta.setDeliveryMinutes(deliveryMinutes);
		eta.setPickupMinutes(20);
		eta.setEtaTimeText(LocalTime.now().plusMinutes(hasDelivery ? deliveryMinutes : 20).format(HM));
		vo.setEta(eta);
		vo.setAddress(fulfillment == 1 ? resolveAddress(memberId, cmd.getAddressId()) : null);
		vo.setRemarkMaxLength(REMARK_MAX);
		return vo;
	}

	/* ==================== M2 提交 ==================== */

	public MallSubmitVO submit(long memberId, CheckoutSubmitCmd cmd) {
		if (cmd == null) {
			throw new BizException(ErrorCode.COMMON_400, "请至少选择一件商品");
		}
		if (!StringUtils.hasText(cmd.getIdempotencyKey())) {
			throw new BizException(ErrorCode.COMMON_400, "缺少幂等键 idempotencyKey");
		}
		String cacheKey = "oms:mall:submit:" + memberId + ":" + cmd.getIdempotencyKey().trim();
		MallSubmitVO cached = readCachedSubmit(cacheKey);
		if (cached != null) {
			return cached;
		}
		String lockKey = cacheKey + ":lock";
		Boolean locked = stringRedisTemplate.opsForValue().setIfAbsent(lockKey, "1", Duration.ofSeconds(30));
		if (!Boolean.TRUE.equals(locked)) {
			for (int i = 0; i < 20; i++) {
				sleepQuietly(150);
				cached = readCachedSubmit(cacheKey);
				if (cached != null) {
					return cached;
				}
			}
			throw new BizException("ORD_008", "订单已提交，请勿重复操作");
		}
		try {
			MallSubmitVO vo = doSubmit(memberId, cmd);
			try {
				stringRedisTemplate.opsForValue().set(cacheKey, objectMapper.writeValueAsString(vo),
						Duration.ofSeconds(1800));
			}
			catch (Exception e) {
				log.warn("提交结果缓存失败 key={}", cacheKey, e);
			}
			return vo;
		}
		finally {
			stringRedisTemplate.delete(lockKey);
		}
	}

	private MallSubmitVO doSubmit(long memberId, CheckoutSubmitCmd cmd) {
		CheckoutPreviewVO p = preview(memberId, cmd);
		if (p.getFulfillment() == 1 && p.getAddress() == null) {
			throw new BizException(ErrorCode.COMMON_400, "请填写收货地址");
		}
		boolean hasCoupon = cmd.getMemberCouponId() != null;
		if (hasCoupon && p.getCoupon() == null) {
			throw new BizException(ErrorCode.COMMON_400,
					"优惠券不可用：" + (p.getCouponRejectedReason() == null ? "请重新选择" : p.getCouponRejectedReason()));
		}
		boolean promoApplied = Boolean.TRUE.equals(p.getPromoApplied());
		BigDecimal afterMemberTotal = p.getAfterMemberTotal() == null ? BigDecimal.ZERO : p.getAfterMemberTotal();
		String couponCode = null;
		Long couponId = p.getCoupon() == null ? null : p.getCoupon().getMemberCouponId();
		BigDecimal couponDiscount = p.getCoupon() == null ? BigDecimal.ZERO : p.getCoupon().getDiscountAmount();
		if (hasCoupon) {
			couponCode = lockCoupon(memberId, couponId, afterMemberTotal, promoApplied, couponDiscount);
		}

		List<Created> created = new ArrayList<>();
		try {
			for (PreviewGroupVO g : p.getGroups()) {
				OrderCreateCmd orderCmd = buildOrderCmd(memberId, cmd, p, g);
				String orderNo = orderService.create(orderCmd);
				OrderVO order = orderService.getByOrderNo(orderNo);
				PaymentVO payment = null;
				try {
					payment = finRemoteClient.getPaymentByOrder(order.getId());
				}
				catch (RuntimeException e) {
					log.warn("提交后查询支付单失败 orderNo={}", orderNo, e);
				}
				created.add(new Created(order, payment, g));
			}
		}
		catch (RuntimeException e) {
			for (Created c : created) {
				try {
					orderService.cancel(c.order.getOrderNo(), "多门店拆单下单失败");
				}
				catch (RuntimeException ex) {
					log.error("拆单失败补偿取消订单异常 orderNo={}", c.order.getOrderNo(), ex);
				}
			}
			if (hasCoupon && couponCode != null) {
				try {
					crmRemoteClient.unlockCouponByInstance(couponId);
				}
				catch (RuntimeException ex) {
					log.error("拆单失败补偿解锁优惠券异常 memberCouponId={}", couponId, ex);
				}
			}
			if (e instanceof BizException) {
				throw e;
			}
			log.error("提交订单异常 memberId={}", memberId, e);
			throw new BizException(ErrorCode.COMMON_500, "提交订单失败，请稍后重试");
		}

		List<SubmitOrderVO> orders = new ArrayList<>();
		LocalTime now = LocalTime.now();
		for (Created c : created) {
			PreviewGroupVO g = c.group;
			boolean delivery = "配送".equals(g.getFulfillmentText());
			SubmitOrderVO so = new SubmitOrderVO();
			so.setOrderNo(c.order.getOrderNo());
			so.setOrderId(c.order.getId());
			so.setStoreId(g.getStoreId());
			so.setStoreName(g.getStoreName());
			so.setFulfillment(delivery ? 1 : 2);
			so.setFulfillmentText(delivery ? "即时配送" : "到店自提");
			so.setStatus(c.order.getStatus() == null ? 0 : c.order.getStatus().intValue());
			so.setStatusText(c.order.getStatus() == null ? "待付款" : "待付款".equals(statusText(c.order.getStatus())) ? "待付款" : statusText(c.order.getStatus()));
			so.setPayableAmount(round2(c.order.getReceivableAmount()));
			so.setPayNo(c.payment == null ? null : c.payment.getPayNo());
			so.setPayStatus(c.payment == null || c.payment.getPayStatus() == null ? 0 : c.payment.getPayStatus());
			so.setPickupCode(c.order.getPickupCode());
			int etaMinutes = delivery ? p.getEta().getDeliveryMinutes() : p.getEta().getPickupMinutes();
			so.setEtaText((delivery ? "预计 " : "预计 ") + now.plusMinutes(etaMinutes).format(HM) + (delivery ? " 送达" : " 可取"));
			so.setItemsText(itemsText(g));
			orders.add(so);
		}

		MallSubmitVO vo = new MallSubmitVO();
		vo.setSplit(orders.size() > 1);
		vo.setOrderCount(orders.size());
		vo.setOrders(orders);
		vo.setTotalPay(p.getTotalPayable());
		vo.setTotalSaved(p.getTotalSaved());
		BigDecimal rate = p.getPointsRate() == null ? BigDecimal.ONE : p.getPointsRate();
		vo.setPointsEarned(p.getTotalPayable().multiply(rate).setScale(0, RoundingMode.FLOOR).intValue());
		return vo;
	}

	private String lockCoupon(long memberId, Long couponId, BigDecimal orderAmount, boolean promoApplied,
			BigDecimal expectedDiscount) {
		CouponVerifyByInstanceCmd verifyCmd = new CouponVerifyByInstanceCmd();
		verifyCmd.setMemberCouponId(couponId);
		verifyCmd.setMemberId(memberId);
		verifyCmd.setOrderAmount(orderAmount);
		verifyCmd.setChannel(CHANNEL_MINI);
		verifyCmd.setPromoApplied(promoApplied);
		CouponVerifyVO verified;
		try {
			verified = crmRemoteClient.verifyCouponByInstance(verifyCmd);
		}
		catch (BizException e) {
			throw new BizException(ErrorCode.COMMON_400, "优惠券不可用：" + e.getMessage());
		}
		if (verified == null) {
			throw new BizException("ORD_004", "金额计算异常，请重新提交");
		}
		BigDecimal actual = round2(verified.getDiscountAmount() == null ? BigDecimal.ZERO : verified.getDiscountAmount());
		if (actual.compareTo(round2(expectedDiscount)) != 0) {
			try {
				crmRemoteClient.unlockCouponByInstance(couponId);
			}
			catch (RuntimeException ignored) {
				// 尽力解锁
			}
			throw new BizException("ORD_004", "金额计算异常，请重新提交");
		}
		return verified.getCouponCode();
	}

	private OrderCreateCmd buildOrderCmd(long memberId, CheckoutSubmitCmd cmd, CheckoutPreviewVO p, PreviewGroupVO g) {
		boolean delivery = "配送".equals(g.getFulfillmentText());
		List<OrderItemCmd> items = new ArrayList<>();
		boolean first = true;
		for (PreviewItemVO item : g.getItems()) {
			SkuDetailVO sku = artDetail(item.getSkuId());
			OrderItemCmd oi = new OrderItemCmd();
			oi.setSkuId(item.getSkuId());
			oi.setProductNameSnap(item.getName());
			oi.setSkuCodeSnap(sku == null ? null : sku.getSkuCode());
			oi.setSpecJsonSnap(sku == null ? null : sku.getSpecJson());
			boolean loose = Boolean.TRUE.equals(item.getLoose());
			oi.setWeighType(loose ? 1 : 2);
			oi.setQty(item.getQty());
			oi.setEstNetWeight(loose ? item.getQty() : null);
			oi.setUnitPrice(item.getDealPrice());
			oi.setOriginPrice(item.getListPrice());
			oi.setDiscountType(item.getDealPriceType());
			BigDecimal discount = (item.getLineSaving() == null ? BigDecimal.ZERO : item.getLineSaving())
					.add(item.getLinePromoSaving() == null ? BigDecimal.ZERO : item.getLinePromoSaving());
			if (first && g.getCouponAllocated() != null && g.getCouponAllocated().signum() > 0) {
				discount = discount.add(g.getCouponAllocated());
			}
			oi.setDiscountAmount(round2(discount));
			oi.setPayAmount(item.getOriginalLineAmount());
			items.add(oi);
			first = false;
		}
		OrderCreateCmd orderCmd = new OrderCreateCmd();
		orderCmd.setChannel(2);
		orderCmd.setOrderType(delivery ? 1 : 2);
		orderCmd.setStoreId(g.getStoreId());
		orderCmd.setMemberId(memberId);
		orderCmd.setPlatformId(0L);
		orderCmd.setItems(items);
		orderCmd.setMemberCouponId(g.getCouponAllocated() != null && g.getCouponAllocated().signum() > 0 ? p.getCoupon().getMemberCouponId() : null);
		orderCmd.setPointsUsed(0);
		orderCmd.setFreightAmount(g.getDeliveryFee() == null ? BigDecimal.ZERO : g.getDeliveryFee());
		orderCmd.setPackAmount(BigDecimal.ZERO);
		if (delivery && p.getAddress() != null) {
			PreviewAddressVO addr = p.getAddress();
			orderCmd.setReceiverName(addr.getReceiverName());
			orderCmd.setReceiverPhone(addr.getPhone());
			orderCmd.setReceiverAddress(addr.getDetail());
		}
		else {
			orderCmd.setReceiverName("到店自提");
			orderCmd.setReceiverPhone(null);
			orderCmd.setReceiverAddress(g.getStoreName() + "·到店自提");
		}
		orderCmd.setDeliveryDistanceKm(null);
		orderCmd.setRemark(sanitizeRemark(cmd.getRemark()));
		orderCmd.setIdempotencyKey(cmd.getIdempotencyKey().trim() + ":" + g.getStoreId());
		return orderCmd;
	}

	/* ==================== 辅助 ==================== */

	private PreviewAddressVO resolveAddress(long memberId, Long addressId) {
		List<MemberAddressVO> addrs;
		try {
			addrs = crmRemoteClient.memberAddresses(memberId);
		}
		catch (RuntimeException e) {
			log.warn("读取会员地址失败 memberId={}", memberId, e);
			return null;
		}
		if (addrs == null || addrs.isEmpty()) {
			return null;
		}
		MemberAddressVO pick = null;
		if (addressId != null) {
			pick = addrs.stream().filter(a -> addressId.equals(a.getId())).findFirst().orElse(null);
		}
		if (pick == null) {
			pick = addrs.stream().filter(a -> Boolean.TRUE.equals(a.getIsDefault())).findFirst().orElse(addrs.get(0));
		}
		PreviewAddressVO vo = new PreviewAddressVO();
		vo.setId(pick.getId());
		vo.setTag(pick.getTag());
		vo.setReceiverName(pick.getReceiverName());
		vo.setPhone(pick.getPhone());
		vo.setPhoneMask(pick.getPhoneMask());
		vo.setDetail(pick.getDetail());
		vo.setIsDefault(pick.getIsDefault());
		return vo;
	}

	private List<CouponOptionVO> crmOptions(long memberId, BigDecimal orderAmount, boolean promoApplied) {
		try {
			List<CouponOptionVO> list = crmRemoteClient.couponOptions(memberId, orderAmount, promoApplied, null,
					CHANNEL_MINI);
			return list == null ? List.of() : list;
		}
		catch (RuntimeException e) {
			log.warn("读取优惠券可选列表失败 memberId={}", memberId, e);
			return List.of();
		}
	}

	private StoreMallBrief storeBrief(Long storeId) {
		if (storeId == null) {
			return null;
		}
		try {
			ApiResult<StoreMallBrief> result = remoteStoreService.mallBrief(storeId);
			if (result == null || !ApiResult.SUCCESS_CODE.equals(result.getCode())) {
				return null;
			}
			return result.getData();
		}
		catch (RuntimeException e) {
			log.warn("调用 STORE 门店简报失败 storeId={}", storeId, e);
			return null;
		}
	}

	private SkuDetailVO artDetail(Long skuId) {
		try {
			ApiResult<SkuDetailVO> result = remoteArtService.getSkuDetail(skuId);
			if (result == null || !ApiResult.SUCCESS_CODE.equals(result.getCode())) {
				return null;
			}
			return result.getData();
		}
		catch (RuntimeException e) {
			log.warn("调用 ART 商品详情失败 skuId={}", skuId, e);
			return null;
		}
	}

	private PriceCalcResultVO requirePrice(Long skuId, Long storeId, long memberId, String name) {
		ApiResult<PriceCalcResultVO> result;
		try {
			result = remoteArtService.calcPrice(skuId, storeId, BigDecimal.ONE, memberId);
		}
		catch (RuntimeException e) {
			throw new BizException(ErrorCode.COMMON_500, "商品计价服务暂不可用，请稍后重试");
		}
		if (result == null || !ApiResult.SUCCESS_CODE.equals(result.getCode()) || result.getData() == null
				|| Boolean.FALSE.equals(result.getData().getSellable())) {
			String code = result == null ? null : result.getCode();
			if (code != null && !ApiResult.SUCCESS_CODE.equals(code) && !"ART_008".equals(code)
					&& !"COMMON_404".equals(code)) {
				throw new BizException(code, result.getMessage() == null ? "商品计价失败" : result.getMessage());
			}
			throw new BizException("ORD_001", "「" + name + "」已下架，请移除");
		}
		return result.getData();
	}

	private BigDecimal sellableQty(Long skuId, Long storeId) {
		BigDecimal value = jdbcTemplate.query(
				"SELECT COALESCE(SUM(sellable_qty), 0) FROM omp_channel_alloc WHERE sku_id = ? AND store_id = ?",
				rs -> rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO, skuId, storeId);
		return value == null ? BigDecimal.ZERO : value;
	}

	private Map<String, Object> deliveryArea(Long storeId) {
		List<Map<String, Object>> rows = jdbcTemplate.queryForList(
				"SELECT delivery_fee, free_threshold, promise_minutes FROM omp_delivery_area "
						+ "WHERE store_id = ? AND status = 1 ORDER BY id LIMIT 1",
				storeId);
		return rows.isEmpty() ? null : rows.get(0);
	}

	private MallSubmitVO readCachedSubmit(String cacheKey) {
		String json = stringRedisTemplate.opsForValue().get(cacheKey);
		if (json == null || json.isBlank()) {
			return null;
		}
		try {
			return objectMapper.readValue(json, MallSubmitVO.class);
		}
		catch (Exception e) {
			return null;
		}
	}

	private static String statusText(Byte status) {
		if (status == null) {
			return "";
		}
		return switch (status) {
			case 0 -> "待付款";
			case 1, 2 -> "待拣货";
			case 3 -> "拣货中";
			case 4 -> "配送中";
			case 5 -> "待自提";
			case 6 -> "已完成";
			case 7 -> "已取消";
			case 8 -> "售后中";
			default -> "";
		};
	}

	private static String itemsText(PreviewGroupVO g) {
		return g.getItems().stream().map(it -> {
			if (Boolean.TRUE.equals(it.getLoose())) {
				return it.getName() + " 散称 " + it.getQty().setScale(1, RoundingMode.HALF_UP).toPlainString() + "kg";
			}
			return it.getName() + " ×" + stripQty(it.getQty());
		}).collect(Collectors.joining(" · "));
	}

	static String stripQty(BigDecimal qty) {
		if (qty == null) {
			return "0";
		}
		BigDecimal s = qty.stripTrailingZeros();
		return s.scale() < 0 ? s.setScale(0).toPlainString() : s.toPlainString();
	}

	private static String specOf(SkuDetailVO sku) {
		String specJson = sku.getSpecJson();
		if (specJson != null && specJson.trim().startsWith("{") && specJson.contains(":")) {
			String rest = specJson.substring(specJson.indexOf(':') + 1).trim();
			if (rest.startsWith("\"")) {
				int end = rest.indexOf('"', 1);
				if (end > 1) {
					return rest.substring(1, end) + " · " + sku.getSaleUnit();
				}
			}
			else {
				int end = rest.indexOf(',');
				String v = (end > 0 ? rest.substring(0, end) : rest).replaceAll("[}]$", "").trim();
				if (!v.isEmpty()) {
					return v + " · " + sku.getSaleUnit();
				}
			}
		}
		return sku.getSaleUnit() == null ? "" : sku.getSaleUnit();
	}

	private static String sanitizeRemark(String remark) {
		if (remark == null) {
			return null;
		}
		String cleaned = remark.replaceAll("<[^>]*>", "").trim();
		if (cleaned.isEmpty()) {
			return null;
		}
		return cleaned.length() > REMARK_MAX ? cleaned.substring(0, REMARK_MAX) : cleaned;
	}

	/**
	 * ART 价格方案类型（1-门店标价 2-会员价 3-活动价 4-临期折价）→ 顾客端优惠类型（0-无 1-会员价 2-活动价 5-临期折价）。
	 */
	public static int mapPriceType(Byte raw) {
		if (raw == null) {
			return 0;
		}
		return switch (raw.intValue()) {
			case 2 -> 1;
			case 3 -> 2;
			case 4 -> 5;
			default -> 0;
		};
	}

	private static BigDecimal round2(BigDecimal value) {
		return value == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
				: value.setScale(2, RoundingMode.HALF_UP);
	}

	private static BigDecimal decimal(Object value) {
		if (value == null) {
			return BigDecimal.ZERO;
		}
		if (value instanceof BigDecimal b) {
			return b;
		}
		return new BigDecimal(String.valueOf(value));
	}

	private static void sleepQuietly(long millis) {
		try {
			Thread.sleep(millis);
		}
		catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	private record Created(OrderVO order, PaymentVO payment, PreviewGroupVO group) {
	}

}