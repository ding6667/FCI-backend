package com.fci.stk.controller;

import com.fci.common.api.ApiResult;
import com.fci.stk.dto.cmd.BatchSaveCmd;
import com.fci.stk.dto.vo.BatchVO;
import com.fci.stk.service.BatchService;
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
 * 库存批次接口（效期与追溯主键）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/batches")
@Tag(name = "库存批次")
public class BatchController {

	private final BatchService batchService;

	@PostMapping
	@PreAuthorize("hasAuthority('stk:batch:manage')")
	@Operation(summary = "新增入库批次")
	public ApiResult<Long> create(@Valid @RequestBody BatchSaveCmd cmd) {
		return ApiResult.ok(batchService.create(cmd));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('stk:batch:view')")
	@Operation(summary = "批次详情")
	public ApiResult<BatchVO> getById(
			@Parameter(description = "批次ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(batchService.getById(id));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('stk:batch:view')")
	@Operation(summary = "按门店查询批次台账（按到期日升序）")
	public ApiResult<List<BatchVO>> list(
			@Parameter(description = "门店ID", example = "1") @RequestParam(required = false, defaultValue = "1")
			Long storeId,
			@Parameter(description = "SKU ID", example = "1") @RequestParam(required = false, defaultValue = "1")
			Long skuId) {
		if (skuId == null) {
			return ApiResult.ok(batchService.listByStore(storeId));
		}
		return ApiResult.ok(batchService.listBySkuAndStore(skuId, storeId));
	}

}