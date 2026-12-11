package com.fci.stk.controller;

import com.fci.common.api.ApiResult;
import com.fci.stk.dto.cmd.WasteRecordSaveCmd;
import com.fci.stk.dto.vo.WasteRecordVO;
import com.fci.stk.service.WasteRecordService;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 报损与转制果切记录接口（BR-05/BR-14）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/waste-records")
@Tag(name = "报损与转制记录")
public class WasteRecordController {

	private final WasteRecordService wasteRecordService;

	@PostMapping
	@PreAuthorize("hasAuthority('stk:waste:manage')")
	@Operation(summary = "新增报损记录（同步扣减批次可售量）")
	public ApiResult<Long> create(@Valid @RequestBody WasteRecordSaveCmd cmd) {
		return ApiResult.ok(wasteRecordService.create(cmd));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('stk:waste:view')")
	@Operation(summary = "报损记录详情")
	public ApiResult<WasteRecordVO> getById(
			@Parameter(description = "报损记录ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(wasteRecordService.getById(id));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('stk:waste:view')")
	@Operation(summary = "按门店查询报损记录（按发生时间倒序）")
	public ApiResult<List<WasteRecordVO>> list(
			@Parameter(description = "门店ID", example = "1") @RequestParam(required = false, defaultValue = "1")
			Long storeId,
			@Parameter(description = "类型：1-报损 2-折价转制果切 3-过期下架 4-运损 5-盘点损失 6-试吃", example = "1")
			@RequestParam(required = false, defaultValue = "1") Integer wasteType) {
		if (wasteType == null) {
			return ApiResult.ok(wasteRecordService.listByStore(storeId));
		}
		return ApiResult.ok(wasteRecordService.listByStoreAndType(storeId, wasteType == null ? null : wasteType.byteValue()));
	}

}