package com.fci.pur.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.pur.dto.cmd.DeliveryAppointmentCreateCmd;
import com.fci.pur.dto.vo.DeliveryAppointmentVO;
import com.fci.pur.service.DeliveryAppointmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 供应商到货预约接口（SCM-004）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/delivery-appointments")
@Tag(name = "到货预约")
public class DeliveryAppointmentController {

	private final DeliveryAppointmentService deliveryAppointmentService;

	@PostMapping
	@Operation(summary = "创建到货预约（时间窗/库位，幂等）")
	@PreAuthorize("hasAuthority('pur:appointment:manage')")
	public ApiResult<DeliveryAppointmentVO> create(@Valid @RequestBody DeliveryAppointmentCreateCmd cmd,
			@RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
		return ApiResult.ok(deliveryAppointmentService.create(cmd, idempotencyKey));
	}

	@GetMapping("/{appointmentNo}")
	@Operation(summary = "到货预约详情")
	@PreAuthorize("hasAuthority('pur:appointment:view')")
	public ApiResult<DeliveryAppointmentVO> getByNo(
			@Parameter(description = "预约单号", example = "DA202612210001") @PathVariable String appointmentNo) {
		return ApiResult.ok(deliveryAppointmentService.getByNo(appointmentNo));
	}

	@GetMapping
	@Operation(summary = "到货预约列表")
	@PreAuthorize("hasAuthority('pur:appointment:view')")
	public ApiResult<PageResult<DeliveryAppointmentVO>> list(
			@Parameter(description = "状态：0-待确认 1-已确认 2-已到店 3-已取消") @RequestParam(required = false) Integer status,
			@RequestParam(required = false) Long supplierId,
			@RequestParam(required = false, defaultValue = "0") Integer page,
			@RequestParam(required = false, defaultValue = "20") Integer size) {
		return ApiResult.ok(
				deliveryAppointmentService.list(status == null ? null : status.byteValue(), supplierId, page, size));
	}

	@PostMapping("/{appointmentNo}:confirm")
	@Operation(summary = "确认预约（0-待确认 → 1-已确认）")
	@PreAuthorize("hasAuthority('pur:appointment:manage')")
	public ApiResult<DeliveryAppointmentVO> confirm(
			@Parameter(description = "预约单号", example = "DA202612210001") @PathVariable String appointmentNo) {
		return ApiResult.ok(deliveryAppointmentService.confirm(appointmentNo));
	}

	@PostMapping("/{appointmentNo}:cancel")
	@Operation(summary = "取消预约（0/1 → 3-已取消）")
	@PreAuthorize("hasAuthority('pur:appointment:manage')")
	public ApiResult<DeliveryAppointmentVO> cancel(
			@Parameter(description = "预约单号", example = "DA202612210001") @PathVariable String appointmentNo,
			@RequestParam(required = false, defaultValue = "") String reason) {
		return ApiResult.ok(deliveryAppointmentService.cancel(appointmentNo, reason));
	}

}