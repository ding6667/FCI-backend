package com.fci.stk.controller;

import com.fci.common.api.ApiResult;
import com.fci.stk.dto.cmd.ColdChainRecordSaveCmd;
import com.fci.stk.dto.vo.ColdChainRecordVO;
import com.fci.stk.service.ColdChainService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 冷链温湿度监控接口（INV-009）。
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "冷链监控")
public class ColdChainController {

	private final ColdChainService coldChainService;

	@PostMapping("/cold-chain-records")
	@PreAuthorize("hasAuthority('stk:inventory:manage')")
	@Operation(summary = "采集温湿度记录（按阈值实时判定越限：温度0~8℃、湿度80~95%，可覆盖）")
	public ApiResult<Long> createRecord(@Valid @RequestBody ColdChainRecordSaveCmd cmd) {
		return ApiResult.ok(coldChainService.createRecord(cmd));
	}

	@GetMapping("/cold-chain-records")
	@PreAuthorize("hasAuthority('stk:inventory:view')")
	@Operation(summary = "查询温湿度采集记录（门店/设备/批次/时间）")
	public ApiResult<List<ColdChainRecordVO>> listRecords(
			@Parameter(description = "门店ID", example = "1") @RequestParam(required = false) Long storeId,
			@Parameter(description = "设备编号", example = "CC-DEV-01") @RequestParam(required = false) String deviceNo,
			@Parameter(description = "批次ID", example = "1") @RequestParam(required = false) Long batchId,
			@Parameter(description = "开始时间", example = "2026-12-01T00:00:00")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
			@Parameter(description = "结束时间", example = "2026-12-31T23:59:59")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {
		return ApiResult.ok(coldChainService.listRecords(storeId, deviceNo, batchId, start, end));
	}

	@GetMapping("/cold-chain-alerts")
	@PreAuthorize("hasAuthority('stk:inventory:view')")
	@Operation(summary = "查询冷链越限告警记录")
	public ApiResult<List<ColdChainRecordVO>> listAlerts(
			@Parameter(description = "门店ID", example = "1") @RequestParam(required = false) Long storeId,
			@Parameter(description = "开始时间", example = "2026-12-01T00:00:00")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
			@Parameter(description = "结束时间", example = "2026-12-31T23:59:59")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {
		return ApiResult.ok(coldChainService.listAlerts(storeId, start, end));
	}

}