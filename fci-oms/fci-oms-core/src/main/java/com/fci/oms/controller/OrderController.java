package com.fci.oms.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.oms.dto.OrderCreateCmd;
import com.fci.oms.dto.OrderStatusLogVO;
import com.fci.oms.dto.OrderVO;
import com.fci.oms.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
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
	@PreAuthorize("hasAuthority('oms:order:manage')")
	@Operation(summary = "创建订单（BR-16 支付超时=创建+10min）")
	public ApiResult<String> create(@Valid @RequestBody OrderCreateCmd cmd) {
		return ApiResult.ok(orderService.create(cmd));
	}

	@GetMapping("/{orderNo}")
	@PreAuthorize("hasAuthority('oms:order:view')")
	@Operation(summary = "订单详情")
	public ApiResult<OrderVO> get(
			@Parameter(description = "订单号", example = "O20261201001") @PathVariable String orderNo) {
		return ApiResult.ok(orderService.getByOrderNo(orderNo));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('oms:order:view')")
	@Operation(summary = "订单分页（memberId/storeId/status 任一过滤）")
	public ApiResult<PageResult<OrderVO>> list(
			@Parameter(description = "会员ID", example = "1") @RequestParam(required = false, defaultValue = "1") Long memberId,
			@Parameter(description = "门店ID", example = "1") @RequestParam(required = false, defaultValue = "1") Long storeId,
			@Parameter(description = "订单状态：0-待支付 1-已支付 2-待拣货 3-拣货中 4-配送中 5-待自提 6-已完成 7-已取消 8-售后中",
					example = "1") @RequestParam(required = false, defaultValue = "1") Integer status,
			@Parameter(description = "页码", example = "1") @RequestParam(required = false, defaultValue = "1") int page,
			@Parameter(description = "每页条数", example = "10") @RequestParam(required = false, defaultValue = "10") int size) {
		Page<OrderVO> data = orderService.list(memberId, storeId, status == null ? null : status.byteValue(), page - 1, size);
		return ApiResult.ok(PageResult.of(data.getContent(), data.getTotalElements(), page, size));
	}

	@PostMapping("/{orderNo}/cancel")
	@PreAuthorize("hasAuthority('oms:order:manage')")
	@Operation(summary = "取消订单（仅待支付）")
	public ApiResult<Void> cancel(
			@Parameter(description = "订单号", example = "O20261201001") @PathVariable String orderNo,
			@Parameter(description = "取消原因", example = "") @RequestParam(required = false, defaultValue = "") String reason) {
		orderService.cancel(orderNo, reason);
		return ApiResult.ok();
	}

	@GetMapping("/{orderNo}/status-log")
	@PreAuthorize("hasAuthority('oms:order:view')")
	@Operation(summary = "状态流转日志")
	public ApiResult<List<OrderStatusLogVO>> statusLog(
			@Parameter(description = "订单号", example = "O20261201001") @PathVariable String orderNo) {
		return ApiResult.ok(orderService.statusLog(orderService.getByOrderNo(orderNo).getId()));
	}

	@PostMapping("/{orderNo}/pickup-verify")
	@PreAuthorize("hasAuthority('oms:order:manage')")
	@Operation(summary = "自提核销（UC-STORE-002，5-待自提→6-已完成）")
	public ApiResult<Void> verifyPickup(
			@Parameter(description = "订单号", example = "O20261201002") @PathVariable String orderNo,
			@Parameter(description = "自提核销码", example = "654321") @RequestParam(required = false, defaultValue = "654321") String pickupCode) {
		orderService.verifyPickup(orderNo, pickupCode);
		return ApiResult.ok();
	}

}