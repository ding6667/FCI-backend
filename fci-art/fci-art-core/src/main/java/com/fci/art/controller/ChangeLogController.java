package com.fci.art.controller;

import com.fci.art.dto.ChangeLogDtos.ChangeLogQuery;
import com.fci.art.dto.ChangeLogDtos.ChangeLogVO;
import com.fci.art.service.ArtChangeLogService;
import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 档案变更追溯接口（PROD-008）：按业务类型/单据/SKU/操作人/时间查询商品与价格关键字段的历史变更。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/change-logs")
@Tag(name = "档案变更追溯")
public class ChangeLogController {

	private final ArtChangeLogService artChangeLogService;

	@GetMapping
	@PreAuthorize("hasAuthority('art:product:view')")
	@Operation(summary = "变更记录分页查询（bizType/bizId/refSkuId/operatorEmpId/startTime/endTime）")
	public ApiResult<PageResult<ChangeLogVO>> query(ChangeLogQuery query) {
		return ApiResult.ok(artChangeLogService.query(query));
	}

}