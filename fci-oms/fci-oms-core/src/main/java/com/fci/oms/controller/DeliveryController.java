package com.fci.oms.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.oms.dto.DeliveryCreateCmd;
import com.fci.oms.dto.DeliveryDispatchCmd;
import com.fci.oms.dto.DeliveryVO;
import com.fci.oms.service.DeliveryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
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
	@PreAuthorize("hasAuthority('oms:delivery:manage')")
	@Operation(summary = "创建配送单")
	public ApiResult<String> create(@Valid @RequestBody DeliveryCreateCmd cmd) {
		return ApiResult.ok(deliveryService.create(cmd));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('oms:delivery:view')")
	@Operation(summary = "配送单分页（storeId/status/riderEmpId 任一过滤）")
	public ApiResult<PageResult<DeliveryVO>> list(
			@Parameter(description = "门店ID", example = "1") @RequestParam(required = false, defaultValue = "1") Long storeId,
			@Parameter(description = "配送状态：0-待派单 1-已派单 2-取货中 3-配送中 4-已送达 5-已完成 6-已取消",
					example = "0") @RequestParam(required = false, defaultValue = "0") Integer status,
			@Parameter(description = "骑手员工ID", example = "1") @RequestParam(required = false, defaultValue = "1") Long riderEmpId,
			@Parameter(description = "页码", example = "1") @RequestParam(required = false, defaultValue = "1") int page,
			@Parameter(description = "每页条数", example = "10") @RequestParam(required = false, defaultValue = "10") int size) {
		Page<DeliveryVO> data = deliveryService.list(storeId, status == null ? null : status.byteValue(), riderEmpId, page - 1, size);
		return ApiResult.ok(PageResult.of(data.getContent(), data.getTotalElements(), page, size));
	}

	@GetMapping("/{deliveryNo}")
	@PreAuthorize("hasAuthority('oms:delivery:view')")
	@Operation(summary = "配送单详情")
	public ApiResult<DeliveryVO> get(
			@Parameter(description = "配送单号", example = "D20261201001") @PathVariable String deliveryNo) {
		return ApiResult.ok(deliveryService.getByDeliveryNo(deliveryNo));
	}

	@PostMapping("/{deliveryNo}/dispatch")
	@PreAuthorize("hasAuthority('oms:delivery:manage')")
	@Operation(summary = "派单（0-待派单→1-已派单）")
	public ApiResult<Void> dispatch(
			@Parameter(description = "配送单号", example = "D20261201001") @PathVariable String deliveryNo,
			@RequestBody DeliveryDispatchCmd cmd) {
		deliveryService.dispatch(deliveryNo, cmd);
		return ApiResult.ok();
	}

	@PostMapping("/{deliveryNo}/pickup")
	@PreAuthorize("hasAuthority('oms:delivery:manage')")
	@Operation(summary = "骑手取货（1-已派单→3-配送中）")
	public ApiResult<Void> pickup(
			@Parameter(description = "配送单号", example = "D20261201001") @PathVariable String deliveryNo) {
		deliveryService.pickup(deliveryNo);
		return ApiResult.ok();
	}

	@PostMapping("/{deliveryNo}/arrive")
	@PreAuthorize("hasAuthority('oms:delivery:manage')")
	@Operation(summary = "送达签收（BR-21 超时分钟数，订单→6-已完成）")
	public ApiResult<Void> arrive(
			@Parameter(description = "配送单号", example = "D20261201001") @PathVariable String deliveryNo,
			@Parameter(description = "签收状态：0-未签收 1-已签收 2-拒收 3-超时未签",
					example = "1") @RequestParam(required = false, defaultValue = "1") Integer signStatus,
			@Parameter(description = "异常原因", example = "") @RequestParam(required = false, defaultValue = "") String abnormalReason) {
		deliveryService.arrive(deliveryNo, signStatus == null ? null : signStatus.byteValue(), abnormalReason);
		return ApiResult.ok();
	}

	@PostMapping("/{deliveryNo}/cancel")
	@PreAuthorize("hasAuthority('oms:delivery:manage')")
	@Operation(summary = "取消配送单")
	public ApiResult<Void> cancel(
			@Parameter(description = "配送单号", example = "D20261201001") @PathVariable String deliveryNo,
			@Parameter(description = "取消原因", example = "") @RequestParam(required = false, defaultValue = "") String reason) {
		deliveryService.cancel(deliveryNo, reason);
		return ApiResult.ok();
	}

}