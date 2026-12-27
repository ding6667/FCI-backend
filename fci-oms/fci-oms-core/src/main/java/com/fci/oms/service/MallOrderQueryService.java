package com.fci.oms.service;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.oms.dto.mall.MallOrderDtos.ItemThumbVO;
import com.fci.oms.dto.mall.MallOrderDtos.OrderCardVO;
import com.fci.oms.dto.mall.MallOrderDtos.OrderCountsVO;
import com.fci.oms.dto.mall.MallOrderDtos.OrderDetailVO;
import com.fci.oms.dto.mall.MallOrderDtos.OrderItemLineVO;
import com.fci.oms.dto.mall.MallOrderDtos.OrderLogVO;
import com.fci.oms.dto.mall.MallOrderDtos.OrderStepVO;
import com.fci.oms.entity.TOrder;
import com.fci.oms.entity.TOrderItem;
import com.fci.oms.entity.TOrderStatusLog;
import com.fci.oms.remote.FinRemoteClient;
import com.fci.oms.repository.OrderItemRepository;
import com.fci.oms.repository.OrderRepository;
import com.fci.oms.repository.OrderStatusLogRepository;
import com.fci.store.api.dto.StoreBrief;
import com.fci.store.api.service.RemoteStoreService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 顾客端订单查询（M3 列表 / M4 详情 / M5 计数 + 内部接口 I13/I14）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MallOrderQueryService {

	private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

	private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

	private static final int DEFAULT_PROMISE_MINUTES = 45;

	private static final int PICKUP_MINUTES = 20;

	private final OrderRepository orderRepository;

	private final OrderItemRepository orderItemRepository;

	private final OrderStatusLogRepository orderStatusLogRepository;

	private final RemoteStoreService remoteStoreService;

	private final FinRemoteClient finRemoteClient;

	/* ---------------- M3 列表 ---------------- */

	public PageResult<OrderCardVO> list(long memberId, String group, int pageNum, int pageSize) {
		int page = Math.max(1, pageNum);
		int size = Math.min(Math.max(1, pageSize), 50);
		PageRequest pageRequest = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createTime"));
		List<Byte> statuses = groupStatuses(group);
		Page<TOrder> data = statuses == null ? orderRepository.findByMemberId(memberId, pageRequest)
				: orderRepository.findByMemberIdAndStatusIn(memberId, statuses, pageRequest);
		Map<Long, String> storeNames = loadStoreNames(data.getContent().stream().map(TOrder::getStoreId).distinct().toList());
		List<OrderCardVO> records = data.getContent().stream()
			.map(o -> toCard(o, storeNames, orderItemRepository.findByOrderId(o.getId()),
					orderStatusLogRepository.findByOrderIdOrderByCreateTimeDesc(o.getId()), true))
			.toList();
		return PageResult.of(records, data.getTotalElements(), page, size);
	}

	/* ---------------- M4 详情 ---------------- */

	public OrderDetailVO detail(long memberId, String orderNo) {
		TOrder order = orderRepository.findByOrderNo(orderNo)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "订单不存在"));
		if (order.getMemberId() == null || order.getMemberId() != memberId) {
			throw new BizException(ErrorCode.COMMON_404, "订单不存在");
		}
		Map<Long, String> storeNames = loadStoreNames(List.of(order.getStoreId()));
		List<TOrderItem> items = orderItemRepository.findByOrderId(order.getId());
		List<TOrderStatusLog> logs = orderStatusLogRepository.findByOrderIdOrderByCreateTimeDesc(order.getId());
		OrderCardVO card = toCard(order, storeNames, items, logs, false);

		OrderDetailVO vo = new OrderDetailVO();
		copyCard(card, vo);
		vo.setItems(items.stream().map(this::toLine).toList());
		vo.setSteps(buildSteps(order, logs));
		vo.setLogs(logs.stream().map(l -> {
			OrderLogVO lv = new OrderLogVO();
			lv.setEvent(l.getEvent());
			lv.setToStatus(l.getToStatus() == null ? null : l.getToStatus().intValue());
			lv.setTimeText(timeText(l.getCreateTime()));
			return lv;
		}).toList());
		vo.setRemark(order.getRemark());
		vo.setReceiverName(order.getReceiverName());
		vo.setReceiverPhone(order.getReceiverPhone());
		vo.setReceiverPhoneMask(maskPhone(order.getReceiverPhone()));
		vo.setReceiverAddress(order.getReceiverAddress());
		return vo;
	}

	private OrderItemLineVO toLine(TOrderItem it) {
		OrderItemLineVO vo = new OrderItemLineVO();
		vo.setOrderItemId(it.getId());
		vo.setSkuId(it.getSkuId());
		vo.setName(it.getProductNameSnap());
		vo.setIconKey(deriveIconKey(it.getProductNameSnap()));
		vo.setSpec(specOf(it.getSpecJsonSnap()));
		vo.setLoose(it.getWeighType() != null && it.getWeighType() == 1);
		vo.setQty(it.getQty());
		vo.setDealPrice(it.getUnitPrice());
		BigDecimal pay = it.getPayAmount() == null ? BigDecimal.ZERO : it.getPayAmount();
		BigDecimal disc = it.getDiscountAmount() == null ? BigDecimal.ZERO : it.getDiscountAmount();
		vo.setLineAmount(pay.subtract(disc).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP));
		return vo;
	}

	/* ---------------- M5 计数 ---------------- */

	public OrderCountsVO counts(long memberId) {
		OrderCountsVO vo = new OrderCountsVO();
		vo.setUnpaid((int) orderRepository.countByMemberIdAndStatusIn(memberId, List.of((byte) 0)));
		vo.setPreparing((int) orderRepository.countByMemberIdAndStatusIn(memberId, List.of((byte) 1, (byte) 2, (byte) 3, (byte) 5)));
		vo.setDelivering((int) orderRepository.countByMemberIdAndStatusIn(memberId, List.of((byte) 4)));
		vo.setDone((int) orderRepository.countByMemberIdAndStatusIn(memberId, List.of((byte) 6)));
		return vo;
	}

	/* ---------------- I13 / I14（内部接口） ---------------- */

	public Map<String, Object> innerByNo(String orderNo) {
		TOrder order = orderRepository.findByOrderNo(orderNo).orElse(null);
		if (order == null) {
			return null;
		}
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("orderId", order.getId());
		map.put("orderNo", order.getOrderNo());
		map.put("memberId", order.getMemberId());
		map.put("storeId", order.getStoreId());
		map.put("storeName", loadStoreNames(List.of(order.getStoreId())).get(order.getStoreId()));
		map.put("status", order.getStatus() == null ? null : order.getStatus().intValue());
		map.put("receivableAmount", order.getReceivableAmount());
		map.put("finishTime", order.getFinishTime() == null ? null : timeText(order.getFinishTime()));
		map.put("remark", order.getRemark());
		map.put("receiverName", order.getReceiverName());
		map.put("receiverPhone", order.getReceiverPhone());
		return map;
	}

	public List<Map<String, Object>> innerFinished(long memberId) {
		List<TOrder> orders = orderRepository.findByMemberIdAndStatusInOrderByCreateTimeDesc(memberId, List.of((byte) 6));
		Map<Long, String> storeNames = loadStoreNames(orders.stream().map(TOrder::getStoreId).distinct().toList());
		List<Map<String, Object>> result = new ArrayList<>();
		for (TOrder o : orders) {
			Map<String, Object> map = new LinkedHashMap<>();
			map.put("orderId", o.getId());
			map.put("orderNo", o.getOrderNo());
			map.put("storeId", o.getStoreId());
			map.put("storeName", storeNames.get(o.getStoreId()));
			BigDecimal received = o.getReceivedAmount() == null || o.getReceivedAmount().signum() <= 0
					? o.getReceivableAmount() : o.getReceivedAmount();
			map.put("paidAmount", received);
			map.put("finishTime", o.getFinishTime());
			map.put("paidTimeText", timeText(o.getFinishTime() != null ? o.getFinishTime() : o.getCreateTime()));
			result.add(map);
		}
		return result;
	}

	/* ---------------- 组装 ---------------- */

	/**
	 * 最近订单（I16 内部接口，供 AI 问果只读查询）：按创建时间倒序取前 limit 条。
	 */
	public List<Map<String, Object>> innerRecent(long memberId, int limit) {
		int size = Math.max(1, Math.min(limit, 10));
		PageResult<OrderCardVO> page = list(memberId, "ALL", 1, size);
		List<Map<String, Object>> result = new ArrayList<>();
		if (page == null || page.getRecords() == null) {
			return result;
		}
		for (OrderCardVO c : page.getRecords()) {
			Map<String, Object> map = new LinkedHashMap<>();
			map.put("orderNo", c.getOrderNo());
			map.put("storeName", c.getStoreName());
			map.put("status", c.getStatus());
			map.put("statusText", c.getStatusText());
			map.put("statusGroup", c.getStatusGroup());
			map.put("fulfillmentText", c.getFulfillmentText());
			map.put("itemsText", c.getItemsText());
			map.put("totalQty", c.getTotalQty());
			map.put("amount", c.getAmount());
			map.put("createTimeText", c.getCreateTimeText());
			map.put("etaText", c.getEtaText());
			map.put("pickupCode", c.getPickupCode());
			result.add(map);
		}
		return result;
	}

	private OrderCardVO toCard(TOrder o, Map<Long, String> storeNames, List<TOrderItem> items,
			List<TOrderStatusLog> logs, boolean withPayNo) {
		OrderCardVO vo = new OrderCardVO();
		vo.setOrderNo(o.getOrderNo());
		vo.setStoreId(o.getStoreId());
		vo.setStoreName(storeNames.getOrDefault(o.getStoreId(), "门店" + o.getStoreId()));
		vo.setChannelText(channelText(o.getChannel()));
		vo.setStatus(o.getStatus() == null ? 0 : o.getStatus().intValue());
		vo.setStatusText(statusText(o.getStatus()));
		vo.setStatusGroup(statusGroup(o.getStatus()));
		vo.setOrderType(o.getOrderType() == null ? 1 : o.getOrderType().intValue());
		vo.setFulfillmentText(o.getOrderType() != null && o.getOrderType() == 2 ? "到店自提" : "即时配送");
		List<ItemThumbVO> thumbs = items.stream().limit(3).map(it -> {
			ItemThumbVO t = new ItemThumbVO();
			t.setSkuId(it.getSkuId());
			t.setIconKey(deriveIconKey(it.getProductNameSnap()));
			return t;
		}).toList();
		vo.setItemThumbs(thumbs);
		vo.setItemsText(itemsText(items));
		BigDecimal totalQty = items.stream().map(it -> it.getQty() == null ? BigDecimal.ZERO : it.getQty())
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		vo.setTotalQty(totalQty.setScale(0, RoundingMode.HALF_UP).intValue());
		vo.setAmount(o.getReceivableAmount() == null ? BigDecimal.ZERO : o.getReceivableAmount());
		vo.setCreateTimeText(timeText(o.getCreateTime()));
		vo.setEtaText(etaText(o, logs));
		vo.setPickupCode(o.getStatus() != null && o.getStatus() == 5 ? o.getPickupCode() : null);
		if (withPayNo && o.getStatus() != null && o.getStatus() == 0) {
			try {
				var payment = finRemoteClient.getPaymentByOrder(o.getId());
				vo.setPayNo(payment == null ? null : payment.getPayNo());
			}
			catch (RuntimeException e) {
				log.debug("查询订单支付单失败 orderNo={}", o.getOrderNo());
			}
		}
		return vo;
	}

	private void copyCard(OrderCardVO src, OrderDetailVO dst) {
		dst.setOrderNo(src.getOrderNo());
		dst.setStoreId(src.getStoreId());
		dst.setStoreName(src.getStoreName());
		dst.setChannelText(src.getChannelText());
		dst.setStatus(src.getStatus());
		dst.setStatusText(src.getStatusText());
		dst.setStatusGroup(src.getStatusGroup());
		dst.setOrderType(src.getOrderType());
		dst.setFulfillmentText(src.getFulfillmentText());
		dst.setItemThumbs(src.getItemThumbs());
		dst.setItemsText(src.getItemsText());
		dst.setTotalQty(src.getTotalQty());
		dst.setAmount(src.getAmount());
		dst.setCreateTimeText(src.getCreateTimeText());
		dst.setEtaText(src.getEtaText());
		dst.setPickupCode(src.getPickupCode());
		dst.setPayNo(src.getPayNo());
	}

	private List<OrderStepVO> buildSteps(TOrder order, List<TOrderStatusLog> logs) {
		boolean pickup = order.getOrderType() != null && order.getOrderType() == 2;
		int status = order.getStatus() == null ? 0 : order.getStatus();
		Map<Integer, Instant> timeByToStatus = new HashMap<>();
		Instant paySuccess = null;
		for (TOrderStatusLog l : logs) {
			if (l.getToStatus() != null && l.getCreateTime() != null) {
				timeByToStatus.merge(l.getToStatus().intValue(), l.getCreateTime(),
						(a, b) -> a.isBefore(b) ? a : b);
			}
			if ("PAY_SUCCESS".equals(l.getEvent()) && l.getCreateTime() != null) {
				paySuccess = paySuccess == null || l.getCreateTime().isBefore(paySuccess) ? l.getCreateTime() : paySuccess;
			}
		}
		boolean paid = status >= 1 && status != 7;
		Instant paidAt = paySuccess != null ? paySuccess : (paid ? (order.getCreateTime() == null ? null : order.getCreateTime()) : null);

		List<OrderStepVO> steps = new ArrayList<>();
		steps.add(step("submitted", "订单已提交", true, order.getCreateTime()));
		steps.add(step("paid", "支付成功", paid, paidAt));

		boolean pickingDone;
		Instant pickingTime;
		if (pickup) {
			pickingDone = status == 2 || status == 3 || status == 4 || status == 5 || status == 6 || status == 8;
			pickingTime = timeByToStatus.containsKey(2) ? timeByToStatus.get(2) : timeByToStatus.get(5);
		}
		else {
			pickingDone = status == 3 || status == 4 || status == 6 || status == 8;
			pickingTime = timeByToStatus.get(3);
		}
		steps.add(step("picking", "门店拣货", pickingDone, pickingTime));

		if (pickup) {
			boolean waitPickup = status == 5 || status == 6;
			steps.add(step("delivering", "待自提", waitPickup, timeByToStatus.get(5)));
			steps.add(step("done", "已取货", status == 6,
					order.getFinishTime() != null ? order.getFinishTime() : timeByToStatus.get(6)));
		}
		else {
			boolean delivering = status == 4 || status == 6;
			steps.add(step("delivering", "配送中", delivering, timeByToStatus.get(4)));
			steps.add(step("done", "已送达", status == 6, order.getArriveTime() != null ? order.getArriveTime()
					: (order.getFinishTime() != null ? order.getFinishTime() : timeByToStatus.get(6))));
		}
		return steps;
	}

	private OrderStepVO step(String key, String label, boolean done, Instant time) {
		OrderStepVO vo = new OrderStepVO();
		vo.setKey(key);
		vo.setLabel(label);
		vo.setDone(done);
		vo.setTimeText(done ? timeText(time) : "待更新");
		return vo;
	}

	private String etaText(TOrder o, List<TOrderStatusLog> logs) {
		if (o.getStatus() == null) {
			return null;
		}
		int status = o.getStatus();
		boolean pickup = o.getOrderType() != null && o.getOrderType() == 2;
		if (status == 0 || status == 7 || status == 8) {
			return null;
		}
		if (status == 6) {
			Instant finish = o.getFinishTime() != null ? o.getFinishTime() : o.getArriveTime();
			return finish == null ? (pickup ? "已完成" : "已送达")
					: "已于 " + LocalDateTime.ofInstant(finish, ZONE).format(HM) + (pickup ? " 取货" : " 送达");
		}
		if (status == 4) {
			Instant promise = o.getPromiseArriveTime();
			return "预计 " + LocalDateTime.ofInstant(promise != null ? promise : plusMinutes(baseTime(o, logs), DEFAULT_PROMISE_MINUTES), ZONE).format(HM) + " 送达";
		}
		if (status == 5) {
			return "预计 " + LocalDateTime.ofInstant(plusMinutes(baseTime(o, logs), PICKUP_MINUTES), ZONE).format(HM) + " 可取";
		}
		if (pickup) {
			return "预计 " + LocalDateTime.ofInstant(plusMinutes(baseTime(o, logs), PICKUP_MINUTES), ZONE).format(HM) + " 可取";
		}
		Instant promise = o.getPromiseArriveTime();
		return "预计 " + LocalDateTime.ofInstant(promise != null ? promise : plusMinutes(baseTime(o, logs), DEFAULT_PROMISE_MINUTES), ZONE).format(HM) + " 送达";
	}

	private Instant baseTime(TOrder o, List<TOrderStatusLog> logs) {
		Instant pay = null;
		for (TOrderStatusLog l : logs) {
			if ("PAY_SUCCESS".equals(l.getEvent()) && l.getCreateTime() != null) {
				pay = pay == null || l.getCreateTime().isBefore(pay) ? l.getCreateTime() : pay;
			}
		}
		if (pay != null) {
			return pay;
		}
		return o.getCreateTime() == null ? Instant.now() : o.getCreateTime();
	}

	private static Instant plusMinutes(Instant base, int minutes) {
		return base.plusSeconds(minutes * 60L);
	}

	private Map<Long, String> loadStoreNames(List<Long> storeIds) {
		List<Long> ids = storeIds.stream().filter(java.util.Objects::nonNull).distinct().toList();
		if (ids.isEmpty()) {
			return Map.of();
		}
		try {
			ApiResult<List<StoreBrief>> result = remoteStoreService.briefs(ids);
			if (result == null || !ApiResult.SUCCESS_CODE.equals(result.getCode()) || result.getData() == null) {
				return Map.of();
			}
			return result.getData().stream().filter(s -> s.id() != null && s.storeName() != null)
				.collect(Collectors.toMap(StoreBrief::id, StoreBrief::storeName, (a, b) -> a));
		}
		catch (RuntimeException e) {
			log.warn("批量查询门店名称失败 ids={}", ids, e);
			return Map.of();
		}
	}

	/* ---------------- 文案工具 ---------------- */

	static List<Byte> groupStatuses(String group) {
		if (group == null || group.isBlank() || "ALL".equalsIgnoreCase(group)) {
			return null;
		}
		return switch (group.trim().toUpperCase()) {
			case "UNPAID" -> List.of((byte) 0);
			case "PREPARING" -> List.of((byte) 1, (byte) 2, (byte) 3, (byte) 5);
			case "DELIVERING" -> List.of((byte) 4);
			case "DONE" -> List.of((byte) 6);
			case "CANCELLED" -> List.of((byte) 7);
			case "AFTER_SALE" -> List.of((byte) 8);
			default -> null;
		};
	}

	public static String statusText(Byte status) {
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

	public static String statusGroup(Byte status) {
		if (status == null) {
			return "UNPAID";
		}
		return switch (status) {
			case 0 -> "UNPAID";
			case 1, 2, 3, 5 -> "PREPARING";
			case 4 -> "DELIVERING";
			case 6 -> "DONE";
			case 7 -> "CANCELLED";
			case 8 -> "AFTER_SALE";
			default -> "ALL";
		};
	}

	private static String channelText(Byte channel) {
		if (channel == null) {
			return "小程序";
		}
		return switch (channel) {
			case 1 -> "门店POS";
			case 2 -> "小程序";
			case 3 -> "美团";
			case 4 -> "饿了么";
			case 5 -> "抖音";
			default -> "小程序";
		};
	}

	private static String itemsText(List<TOrderItem> items) {
		return items.stream().map(it -> {
			String name = it.getProductNameSnap() == null ? "商品" : it.getProductNameSnap();
			if (it.getWeighType() != null && it.getWeighType() == 1) {
				BigDecimal q = it.getQty() == null ? BigDecimal.ZERO : it.getQty();
				return name + " 散称 " + q.setScale(1, RoundingMode.HALF_UP).toPlainString() + "kg";
			}
			return name + " ×" + MallCheckoutService.stripQty(it.getQty());
		}).collect(Collectors.joining(" · "));
	}

	public static String timeText(Instant instant) {
		if (instant == null) {
			return "待更新";
		}
		LocalDateTime time = LocalDateTime.ofInstant(instant, ZONE);
		LocalDate today = LocalDate.now(ZONE);
		String hm = time.format(HM);
		if (time.toLocalDate().equals(today)) {
			return "今天 " + hm;
		}
		if (time.toLocalDate().equals(today.minusDays(1))) {
			return "昨天 " + hm;
		}
		if (time.getYear() == today.getYear()) {
			return String.format("%02d-%02d %s", time.getMonthValue(), time.getDayOfMonth(), hm);
		}
		return String.format("%04d-%02d-%02d %s", time.getYear(), time.getMonthValue(), time.getDayOfMonth(), hm);
	}

	static String maskPhone(String phone) {
		if (phone == null || phone.length() < 7) {
			return phone;
		}
		return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
	}

	static String specOf(String specJson) {
		if (specJson == null || specJson.isBlank()) {
			return null;
		}
		String text = specJson.trim();
		if (text.startsWith("{") && text.contains(":")) {
			String rest = text.substring(text.indexOf(':') + 1).trim();
			if (rest.startsWith("\"")) {
				int end = rest.indexOf('"', 1);
				if (end > 1) {
					return rest.substring(1, end);
				}
			}
			else {
				int end = rest.indexOf(',');
				return (end > 0 ? rest.substring(0, end) : rest).replaceAll("[}]$", "").trim();
			}
		}
		return text;
	}

	public static String deriveIconKey(String name) {
		String n = name == null ? "" : name.toLowerCase();
		String[][] rules = {
				{ "草莓", "strawberry" }, { "车厘子", "cherry" }, { "樱桃", "cherry" }, { "芒果", "mango" },
				{ "苹果", "apple" }, { "橙", "orange" }, { "橘", "orange" }, { "柑", "orange" }, { "提子", "grape" },
				{ "葡萄", "grape" }, { "西瓜", "watermelon" }, { "蓝莓", "blueberry" }, { "果切", "cut" },
				{ "拼盘", "cut" }, { "榴莲", "durian" }, { "梨", "pear" }, { "番茄", "tomato" }, { "圣女果", "tomato" },
				{ "礼盒", "gift" } };
		for (String[] rule : rules) {
			if (n.contains(rule[0])) {
				return rule[1];
			}
		}
		return "gift";
	}

}