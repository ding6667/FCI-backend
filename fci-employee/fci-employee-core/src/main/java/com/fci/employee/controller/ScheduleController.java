package com.fci.employee.controller;

import com.fci.common.api.ApiResult;
import com.fci.employee.dto.vo.BatchResult;
import com.fci.employee.dto.cmd.ScheduleBatchCmd;
import com.fci.employee.dto.cmd.ScheduleCopyCmd;
import com.fci.employee.dto.vo.ScheduleVO;
import com.fci.employee.security.OperatorContext;
import com.fci.employee.service.ScheduleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 周排班接口（hr-phase2-design.md §4.2）
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "排班管理")
public class ScheduleController {

	private final ScheduleService scheduleService;

	@GetMapping("/schedules")
	@PreAuthorize("hasAuthority('hr:schedule')")
	@Operation(summary = "排班区间查询")
	public ApiResult<List<ScheduleVO>> list(
			@Parameter(description = "门店ID（可选）", example = "1") @RequestParam(required = false, defaultValue = "1") Long storeId,
			@Parameter(description = "开始日期 yyyy-MM-dd", example = "2026-12-01") @RequestParam(required = false, defaultValue = "2026-12-01")
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
			@Parameter(description = "结束日期 yyyy-MM-dd", example = "2026-12-31") @RequestParam(required = false, defaultValue = "2026-12-31")
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
		return ApiResult.ok(scheduleService.list(storeId, startDate, endDate));
	}

	@PostMapping("/schedules:batch")
	@PreAuthorize("hasAuthority('hr:schedule')")
	@Operation(summary = "批量排班")
	public ApiResult<BatchResult> batch(@Valid @RequestBody ScheduleBatchCmd cmd) {
		return ApiResult.ok(scheduleService.batchSave(cmd, OperatorContext.currentEmpId()));
	}

	@PostMapping("/schedules:copy")
	@PreAuthorize("hasAuthority('hr:schedule')")
	@Operation(summary = "周排班复制")
	public ApiResult<BatchResult> copy(@Valid @RequestBody ScheduleCopyCmd cmd) {
		return ApiResult.ok(scheduleService.copyWeek(cmd, OperatorContext.currentEmpId()));
	}

	@PostMapping("/schedules/{id}:publish")
	@PreAuthorize("hasAuthority('hr:schedule')")
	@Operation(summary = "发布排班")
	public ApiResult<Void> publish(
			@Parameter(description = "排班ID", example = "1") @PathVariable Long id) {
		scheduleService.publish(id, OperatorContext.currentEmpId());
		return ApiResult.ok();
	}

	@PostMapping("/schedules/{id}:lock")
	@PreAuthorize("hasAuthority('hr:schedule')")
	@Operation(summary = "锁定排班")
	public ApiResult<Void> lock(
			@Parameter(description = "排班ID", example = "1") @PathVariable Long id) {
		scheduleService.lock(id, OperatorContext.currentEmpId());
		return ApiResult.ok();
	}

	@GetMapping("/schedules/mine")
	@Operation(summary = "我的排班")
	public ApiResult<List<ScheduleVO>> mine(
			@Parameter(description = "开始日期 yyyy-MM-dd", example = "2026-12-01") @RequestParam(required = false, defaultValue = "2026-12-01")
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
			@Parameter(description = "结束日期 yyyy-MM-dd", example = "2026-12-31") @RequestParam(required = false, defaultValue = "2026-12-31")
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
		return ApiResult.ok(scheduleService.mine(startDate, endDate));
	}

}