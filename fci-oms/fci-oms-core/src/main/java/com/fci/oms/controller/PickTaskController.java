package com.fci.oms.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.oms.dto.PickSubmitCmd;
import com.fci.oms.dto.PickTaskVO;
import com.fci.oms.dto.ShortageReportCmd;
import com.fci.oms.dto.ShortageSubstituteCmd;
import com.fci.oms.dto.SubstituteVO;
import com.fci.oms.service.PickTaskService;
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
 * 拣货与复核接口（UC-OMS-005、BR-19/29）。
 *
 * @author fci
 */
@RestController
@RequestMapping("/pick-tasks")
@RequiredArgsConstructor
@Tag(name = "拣货")
public class PickTaskController {

	private final PickTaskService pickTaskService;

	@GetMapping
	@PreAuthorize("hasAuthority('oms:pick:view')")
	@Operation(summary = "拣货任务分页（storeId/status 任一过滤）")
	public ApiResult<PageResult<PickTaskVO>> list(
			@Parameter(description = "门店ID", example = "1") @RequestParam(required = false, defaultValue = "1") Long storeId,
			@Parameter(description = "任务状态：0-待拣 1-拣货中 2-待顾客确认 3-已复核 4-缺货挂起",
					example = "0") @RequestParam(required = false, defaultValue = "0") Integer status,
			@Parameter(description = "页码", example = "1") @RequestParam(required = false, defaultValue = "1") int page,
			@Parameter(description = "每页条数", example = "10") @RequestParam(required = false, defaultValue = "10") int size) {
		Page<PickTaskVO> data = pickTaskService.list(storeId, status == null ? null : status.byteValue(), page - 1, size);
		return ApiResult.ok(PageResult.of(data.getContent(), data.getTotalElements(), page, size));
	}

	@GetMapping("/{taskNo}")
	@PreAuthorize("hasAuthority('oms:pick:view')")
	@Operation(summary = "拣货任务详情")
	public ApiResult<PickTaskVO> get(
			@Parameter(description = "拣货任务号", example = "PT20261201001") @PathVariable String taskNo) {
		return ApiResult.ok(pickTaskService.getByTaskNo(taskNo));
	}

	@GetMapping("/order/{orderId}")
	@PreAuthorize("hasAuthority('oms:pick:view')")
	@Operation(summary = "订单拣货任务列表")
	public ApiResult<List<PickTaskVO>> listByOrder(
			@Parameter(description = "订单ID", example = "1") @PathVariable Long orderId) {
		return ApiResult.ok(pickTaskService.listByOrder(orderId));
	}

	@PostMapping("/{taskNo}/start")
	@PreAuthorize("hasAuthority('oms:pick:manage')")
	@Operation(summary = "开始拣货（0-待拣→1-拣货中，订单→3-拣货中）")
	public ApiResult<Void> start(
			@Parameter(description = "拣货任务号", example = "PT20261201001") @PathVariable String taskNo,
			@Parameter(description = "拣货员员工ID", example = "1") @RequestParam(required = false, defaultValue = "1") Long pickerEmpId) {
		pickTaskService.start(taskNo, pickerEmpId);
		return ApiResult.ok();
	}

	@PostMapping("/{taskNo}/submit")
	@PreAuthorize("hasAuthority('oms:pick:manage')")
	@Operation(summary = "提交拣货结果（BR-19 补差、BR-29 缺货挂起）")
	public ApiResult<PickTaskVO> submit(
			@Parameter(description = "拣货任务号", example = "PT20261201001") @PathVariable String taskNo,
			@Valid @RequestBody PickSubmitCmd cmd) {
		return ApiResult.ok(pickTaskService.submit(taskNo, cmd));
	}

	@PostMapping("/{taskNo}/confirm-diff")
	@PreAuthorize("hasAuthority('oms:pick:manage')")
	@Operation(summary = "顾客确认补差（2-待顾客确认→3-已复核）")
	public ApiResult<Void> confirmDiff(
			@Parameter(description = "拣货任务号", example = "PT20261201001") @PathVariable String taskNo) {
		pickTaskService.confirmDiff(taskNo);
		return ApiResult.ok();
	}

	@PostMapping("/{taskNo}/shortage")
	@PreAuthorize("hasAuthority('oms:pick:manage')")
	@Operation(summary = "缺货上报（REQ-ORDER-010，任务→4-缺货挂起）")
	public ApiResult<PickTaskVO> reportShortage(
			@Parameter(description = "拣货任务号", example = "PT20261201001") @PathVariable String taskNo,
			@Valid @RequestBody ShortageReportCmd cmd) {
		return ApiResult.ok(pickTaskService.reportShortage(taskNo, cmd));
	}

	@PostMapping("/{taskNo}/shortage/substitute")
	@PreAuthorize("hasAuthority('oms:pick:manage')")
	@Operation(summary = "缺货等价替换（BR-11，替换SKU+重算差额+差额退款/补收）")
	public ApiResult<List<SubstituteVO>> substitute(
			@Parameter(description = "拣货任务号", example = "PT20261201001") @PathVariable String taskNo,
			@Valid @RequestBody ShortageSubstituteCmd cmd) {
		return ApiResult.ok(pickTaskService.substitute(taskNo, cmd));
	}

	@GetMapping("/{taskNo}/substitutes")
	@PreAuthorize("hasAuthority('oms:pick:view')")
	@Operation(summary = "缺货替换记录")
	public ApiResult<List<SubstituteVO>> listSubstitutes(
			@Parameter(description = "拣货任务号", example = "PT20261201001") @PathVariable String taskNo) {
		return ApiResult.ok(pickTaskService.listSubstitutes(taskNo));
	}

}