package com.fci.oms.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.oms.dto.PickSubmitCmd;
import com.fci.oms.dto.PickTaskVO;
import com.fci.oms.service.PickTaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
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
	@Operation(summary = "拣货任务分页（storeId/status 任一过滤）")
	public ApiResult<PageResult<PickTaskVO>> list(@RequestParam(required = false) Long storeId,
			@RequestParam(required = false) Byte status, @RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "10") int size) {
		Page<PickTaskVO> data = pickTaskService.list(storeId, status, page - 1, size);
		return ApiResult.ok(PageResult.of(data.getContent(), data.getTotalElements(), page, size));
	}

	@GetMapping("/{taskNo}")
	@Operation(summary = "拣货任务详情")
	public ApiResult<PickTaskVO> get(@PathVariable String taskNo) {
		return ApiResult.ok(pickTaskService.getByTaskNo(taskNo));
	}

	@GetMapping("/order/{orderId}")
	@Operation(summary = "订单拣货任务列表")
	public ApiResult<List<PickTaskVO>> listByOrder(@PathVariable Long orderId) {
		return ApiResult.ok(pickTaskService.listByOrder(orderId));
	}

	@PostMapping("/{taskNo}/start")
	@Operation(summary = "开始拣货（0-待拣→1-拣货中，订单→3-拣货中）")
	public ApiResult<Void> start(@PathVariable String taskNo, @RequestParam(required = false) Long pickerEmpId) {
		pickTaskService.start(taskNo, pickerEmpId);
		return ApiResult.ok();
	}

	@PostMapping("/{taskNo}/submit")
	@Operation(summary = "提交拣货结果（BR-19 补差、BR-29 缺货挂起）")
	public ApiResult<PickTaskVO> submit(@PathVariable String taskNo, @Valid @RequestBody PickSubmitCmd cmd) {
		return ApiResult.ok(pickTaskService.submit(taskNo, cmd));
	}

	@PostMapping("/{taskNo}/confirm-diff")
	@Operation(summary = "顾客确认补差（2-待顾客确认→3-已复核）")
	public ApiResult<Void> confirmDiff(@PathVariable String taskNo) {
		pickTaskService.confirmDiff(taskNo);
		return ApiResult.ok();
	}

}
