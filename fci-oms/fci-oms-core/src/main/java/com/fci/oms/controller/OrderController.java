package com.fci.oms.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.oms.dto.OrderCreateCmd;
import com.fci.oms.dto.OrderStatusLogVO;
import com.fci.oms.dto.OrderVO;
import com.fci.oms.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 订单受理接口（UC-OMS-001、UC-STORE-002）。
 *
 * @author fci
 */
@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
@Tag(name = "订单")
public class OrderController {

	private final OrderService orderService;

	@PostMapping
	@Operation(summary = "创建订单（BR-16 支付超时=创建+10min）")
	public ApiResult<String> create(@Valid @RequestBody OrderCreateCmd cmd) {
		return ApiResult.ok(orderService.create(cmd));
	}

	@GetMapping("/{orderNo}")
	@Operation(summary = "订单详情")
	public ApiResult<OrderVO> get(@PathVariable String orderNo) {
		return ApiResult.ok(orderService.getByOrderNo(orderNo));
	}

	@GetMapping
	@Operation(summary = "订单分页（memberId/storeId/status 任一过滤）")
	public ApiResult<PageResult<OrderVO>> list(@RequestParam(required = false) Long memberId,
			@RequestParam(required = false) Long storeId, @RequestParam(required = false) Byte status,
			@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size) {
		Page<OrderVO> data = orderService.list(memberId, storeId, status, page - 1, size);
		return ApiResult.ok(PageResult.of(data.getContent(), data.getTotalElements(), page, size));
	}

	@PostMapping("/{orderNo}/cancel")
	@Operation(summary = "取消订单（仅待支付）")
	public ApiResult<Void> cancel(@PathVariable String orderNo, @RequestParam(required = false) String reason) {
		orderService.cancel(orderNo, reason);
		return ApiResult.ok();
	}

	@GetMapping("/{orderNo}/status-log")
	@Operation(summary = "状态流转日志")
	public ApiResult<List<OrderStatusLogVO>> statusLog(@PathVariable String orderNo) {
		return ApiResult.ok(orderService.statusLog(orderService.getByOrderNo(orderNo).getId()));
	}

	@PostMapping("/{orderNo}/pickup-verify")
	@Operation(summary = "自提核销（UC-STORE-002，5-待自提→6-已完成）")
	public ApiResult<Void> verifyPickup(@PathVariable String orderNo, @RequestParam String pickupCode) {
		orderService.verifyPickup(orderNo, pickupCode);
		return ApiResult.ok();
	}

}
