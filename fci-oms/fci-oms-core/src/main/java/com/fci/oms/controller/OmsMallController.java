package com.fci.oms.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.oms.dto.mall.MallOrderDtos.CheckoutPreviewCmd;
import com.fci.oms.dto.mall.MallOrderDtos.CheckoutPreviewVO;
import com.fci.oms.dto.mall.MallOrderDtos.CheckoutSubmitCmd;
import com.fci.oms.dto.mall.MallOrderDtos.MallSubmitVO;
import com.fci.oms.dto.mall.MallOrderDtos.OrderCardVO;
import com.fci.oms.dto.mall.MallOrderDtos.OrderCountsVO;
import com.fci.oms.dto.mall.MallOrderDtos.OrderDetailVO;
import com.fci.oms.service.MallCheckoutService;
import com.fci.oms.service.MallOrderQueryService;
import com.fci.security.web.CurrentMemberResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 顾客端订单接口（M1–M5），网关 /api/oms/m/orders**。
 */
@RestController
@RequestMapping("/m")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('MALL_MEMBER')")
@Tag(name = "顾客端-订单")
public class OmsMallController {

	private final MallCheckoutService checkoutService;

	private final MallOrderQueryService queryService;

	private final CurrentMemberResolver currentMember;

	@PostMapping("/orders:preview")
	@Operation(summary = "M1 确认订单试算（按门店分组/会员价/券/配送费/ETA）")
	public ApiResult<CheckoutPreviewVO> preview(@RequestBody CheckoutPreviewCmd cmd) {
		return ApiResult.ok(checkoutService.preview(currentMember.requireId(), cmd));
	}

	@PostMapping("/orders:submit")
	@Operation(summary = "M2 提交订单（按门店拆单、锁券、幂等）")
	public ApiResult<MallSubmitVO> submit(@RequestBody CheckoutSubmitCmd cmd) {
		return ApiResult.ok(checkoutService.submit(currentMember.requireId(), cmd));
	}

	@GetMapping("/orders")
	@Operation(summary = "M3 订单列表（ALL/UNPAID/PREPARING/DELIVERING/DONE）")
	public ApiResult<PageResult<OrderCardVO>> orders(@RequestParam(required = false, defaultValue = "ALL") String group,
			@RequestParam(required = false, defaultValue = "1") int pageNum,
			@RequestParam(required = false, defaultValue = "10") int pageSize) {
		return ApiResult.ok(queryService.list(currentMember.requireId(), group, pageNum, pageSize));
	}

	@GetMapping("/orders/counts")
	@Operation(summary = "M5 个人中心订单计数")
	public ApiResult<OrderCountsVO> counts() {
		return ApiResult.ok(queryService.counts(currentMember.requireId()));
	}

	@GetMapping("/orders/{orderNo}")
	@Operation(summary = "M4 订单详情（明细 + 进度 5 步 + 日志）")
	public ApiResult<OrderDetailVO> detail(@PathVariable String orderNo) {
		return ApiResult.ok(queryService.detail(currentMember.requireId(), orderNo));
	}

}