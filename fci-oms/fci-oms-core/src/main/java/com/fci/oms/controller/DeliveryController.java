package com.fci.oms.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.oms.dto.DeliveryCreateCmd;
import com.fci.oms.dto.DeliveryDispatchCmd;
import com.fci.oms.dto.DeliveryVO;
import com.fci.oms.service.DeliveryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

/**
 * 配送与签收接口（UC-OMS-007、BR-15/20/21）。
 *
 * @author fci
 */
@RestController
@RequestMapping("/deliveries")
@RequiredArgsConstructor
@Tag(name = "配送")
public class DeliveryController {

	private final DeliveryService deliveryService;

	@PostMapping
	@Operation(summary = "创建配送单")
	public ApiResult<String> create(@Valid @RequestBody DeliveryCreateCmd cmd) {
		return ApiResult.ok(deliveryService.create(cmd));
	}

	@GetMapping
	@Operation(summary = "配送单分页（storeId/status/riderEmpId 任一过滤）")
	public ApiResult<PageResult<DeliveryVO>> list(@RequestParam(required = false) Long storeId,
			@RequestParam(required = false) Byte status, @RequestParam(required = false) Long riderEmpId,
			@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size) {
		Page<DeliveryVO> data = deliveryService.list(storeId, status, riderEmpId, page - 1, size);
		return ApiResult.ok(PageResult.of(data.getContent(), data.getTotalElements(), page, size));
	}

	@GetMapping("/{deliveryNo}")
	@Operation(summary = "配送单详情")
	public ApiResult<DeliveryVO> get(@PathVariable String deliveryNo) {
		return ApiResult.ok(deliveryService.getByDeliveryNo(deliveryNo));
	}

	@PostMapping("/{deliveryNo}/dispatch")
	@Operation(summary = "派单（0-待派单→1-已派单）")
	public ApiResult<Void> dispatch(@PathVariable String deliveryNo, @RequestBody DeliveryDispatchCmd cmd) {
		deliveryService.dispatch(deliveryNo, cmd);
		return ApiResult.ok();
	}

	@PostMapping("/{deliveryNo}/pickup")
	@Operation(summary = "骑手取货（1-已派单→3-配送中）")
	public ApiResult<Void> pickup(@PathVariable String deliveryNo) {
		deliveryService.pickup(deliveryNo);
		return ApiResult.ok();
	}

	@PostMapping("/{deliveryNo}/arrive")
	@Operation(summary = "送达签收（BR-21 超时分钟数，订单→6-已完成）")
	public ApiResult<Void> arrive(@PathVariable String deliveryNo, @RequestParam(required = false) Byte signStatus,
			@RequestParam(required = false) String abnormalReason) {
		deliveryService.arrive(deliveryNo, signStatus, abnormalReason);
		return ApiResult.ok();
	}

	@PostMapping("/{deliveryNo}/cancel")
	@Operation(summary = "取消配送单")
	public ApiResult<Void> cancel(@PathVariable String deliveryNo, @RequestParam(required = false) String reason) {
		deliveryService.cancel(deliveryNo, reason);
		return ApiResult.ok();
	}

}
