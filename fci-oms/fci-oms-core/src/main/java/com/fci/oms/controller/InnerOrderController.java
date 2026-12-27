package com.fci.oms.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.oms.api.MemberOrderStatVO;
import com.fci.oms.api.OrderBriefVO;
import com.fci.oms.api.OrderPayInfoVO;
import com.fci.oms.constant.OmsConstants;
import com.fci.oms.dto.AfterSaleTicketVO;
import com.fci.oms.entity.TOrder;
import com.fci.oms.repository.OrderRepository;
import com.fci.oms.service.AfterSaleService;
import com.fci.oms.service.MallOrderQueryService;
import com.fci.oms.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * 订单域内部接口，仅服务间调用（/inner/order/**、/inner/oms/**）。
 *
 * <p>
 * /inner/order 兼容 FIN 支付域与 CRM 会员域既有 Feign 契约（name="fci-order"，
 * 上游需将服务名改为 fci-oms 后经注册中心负载均衡，见 docs/api-contract.md）。
 * </p>
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "内部接口")
public class InnerOrderController {

	private static final List<Byte> UNFINISHED_STATUSES = List.of(OmsConstants.ORDER_UNPAID, OmsConstants.ORDER_PAID,
			OmsConstants.ORDER_WAIT_PICK, OmsConstants.ORDER_PICKING, OmsConstants.ORDER_DELIVERING,
			OmsConstants.ORDER_WAIT_SELF_PICKUP, OmsConstants.ORDER_AFTER_SALE);

	private final OrderRepository orderRepository;

	private final OrderService orderService;

	private final AfterSaleService afterSaleService;

	private final MallOrderQueryService mallOrderQueryService;

	@GetMapping("/inner/order/pay-info")
	@Operation(summary = "订单支付要素（FIN 支付前校验）")
	public ApiResult<OrderPayInfoVO> payInfo(
			@Parameter(description = "订单ID", example = "1") @RequestParam(name = "orderId", required = false, defaultValue = "1") Long orderId) {
		TOrder order = orderService.requireOrder(orderId);
		OrderPayInfoVO vo = new OrderPayInfoVO();
		vo.setOrderId(order.getId());
		vo.setOrderNo(order.getOrderNo());
		vo.setStatus(order.getStatus().intValue());
		vo.setReceivableAmount(order.getReceivableAmount());
		vo.setStoreId(order.getStoreId());
		vo.setMemberId(order.getMemberId());
		return ApiResult.ok(vo);
	}

	@PostMapping("/inner/order/paid")
	@Operation(summary = "支付成功回调（FIN），推进订单状态")
	public ApiResult<Void> notifyPaid(
			@Parameter(description = "订单ID", example = "1") @RequestParam(name = "orderId", required = false, defaultValue = "1") Long orderId,
			@Parameter(description = "支付流水号", example = "P20261201001") @RequestParam(name = "payNo", required = false, defaultValue = "P20261201001") String payNo,
			@Parameter(description = "支付金额", example = "19.80") @RequestParam(name = "amount", required = false, defaultValue = "19.80") BigDecimal amount) {
		orderService.notifyPaid(orderId, payNo, amount);
		return ApiResult.ok();
	}

	@GetMapping({"/inner/order/members/{memberId}/unfinished-count", "/inner/order/members/unfinished-count"})
	@Operation(summary = "会员未完成订单数（CRM 注销前校验）")
	public ApiResult<Long> countUnfinishedOrders(
			@Parameter(description = "会员ID（路径变量）", example = "1") @PathVariable(name = "memberId",
					required = false) String pathMemberId,
			@Parameter(description = "会员ID（query 参数兼容）", example = "1") @RequestParam(name = "memberId",
					required = false, defaultValue = "1") Long paramMemberId) {
		Long memberId = resolveMemberId(pathMemberId, paramMemberId);
		return ApiResult.ok(orderRepository.countByMemberIdAndStatusIn(memberId, UNFINISHED_STATUSES));
	}

	@GetMapping({"/inner/order/members/{memberId}/stat", "/inner/order/members/stat"})
	@Operation(summary = "会员近90天消费统计（CRM RFM）")
	public ApiResult<MemberOrderStatVO> memberOrderStat(
			@Parameter(description = "会员ID（路径变量）", example = "1") @PathVariable(name = "memberId",
					required = false) String pathMemberId,
			@Parameter(description = "会员ID（query 参数兼容）", example = "1") @RequestParam(name = "memberId",
					required = false, defaultValue = "1") Long paramMemberId) {
		Long memberId = resolveMemberId(pathMemberId, paramMemberId);
		MemberOrderStatVO vo = new MemberOrderStatVO();
		Instant now = Instant.now();
		TOrder latest = orderRepository
			.findFirstByMemberIdAndStatusNotOrderByCreateTimeDesc(memberId, OmsConstants.ORDER_CANCELLED)
			.orElse(null);
		vo.setRecencyDays(latest == null ? null : (int) Math.max(Duration.between(latest.getCreateTime(), now).toDays(), 0));
		List<TOrder> recent = orderRepository
			.findByMemberIdAndStatusNotAndCreateTimeAfter(memberId, OmsConstants.ORDER_CANCELLED,
					now.minus(Duration.ofDays(90)));
		vo.setFrequency(recent.size());
		vo.setMonetary(recent.stream().map(TOrder::getReceivableAmount)
			.reduce(BigDecimal.ZERO, BigDecimal::add));
		return ApiResult.ok(vo);
	}

	@GetMapping("/inner/oms/order/{orderId}")
	@Operation(summary = "订单摘要（渠道端/门店端查询）")
	public ApiResult<OrderBriefVO> getOrderBrief(
			@Parameter(description = "订单ID", example = "1") @PathVariable("orderId") Long orderId) {
		TOrder order = orderService.requireOrder(orderId);
		OrderBriefVO vo = new OrderBriefVO();
		vo.setOrderId(order.getId());
		vo.setOrderAmount(order.getReceivableAmount());
		vo.setStatus(order.getStatus());
		return ApiResult.ok(vo);
	}

	@GetMapping("/inner/order/tickets/by-batch")
	@Operation(summary = "按批次查售后工单（批次召回影响面）")
	public ApiResult<List<AfterSaleTicketVO>> listTicketsByBatch(
			@Parameter(description = "批次号", example = "B20261208-101-S01-001") @RequestParam("batchNo") String batchNo) {
		return ApiResult.ok(afterSaleService.listTicketsByBatch(batchNo));
	}

	@GetMapping("/inner/oms/orders/by-no/{orderNo}")
	@Operation(summary = "I13 按订单号取订单摘要（顾客端发票开具前校验）")
	public ApiResult<java.util.Map<String, Object>> orderByNo(@PathVariable("orderNo") String orderNo) {
		return ApiResult.ok(mallOrderQueryService.innerByNo(orderNo));
	}

	@GetMapping("/inner/oms/orders/finished")
	@Operation(summary = "I14 会员已完成订单摘要列表（顾客端可开票订单）")
	public ApiResult<List<java.util.Map<String, Object>>> finishedOrders(@RequestParam("memberId") Long memberId) {
		return ApiResult.ok(mallOrderQueryService.innerFinished(memberId));
	}

	@GetMapping("/inner/oms/orders/recent")
	@Operation(summary = "I16 会员最近订单（供 AI 问果只读查询）")
	public ApiResult<List<java.util.Map<String, Object>>> recentOrders(@RequestParam("memberId") Long memberId,
			@RequestParam(value = "limit", required = false, defaultValue = "5") Integer limit) {
		return ApiResult.ok(mallOrderQueryService.innerRecent(memberId, limit == null ? 5 : limit));
	}

	private Long resolveMemberId(String pathMemberId, Long paramMemberId) {
		if (paramMemberId != null) {
			return paramMemberId;
		}
		if (pathMemberId != null && pathMemberId.matches("\\d+")) {
			return Long.parseLong(pathMemberId);
		}
		throw new BizException(ErrorCode.COMMON_400, "memberId 不能为空");
	}

}