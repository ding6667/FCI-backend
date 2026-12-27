package com.fci.fin.controller;

import com.fci.common.api.ApiResult;
import com.fci.fin.dto.mall.MallPayDtos.InvoiceApplyVO;
import com.fci.fin.dto.mall.MallPayDtos.InvoiceEligibleVO;
import com.fci.fin.dto.mall.MallPayDtos.MallInvoiceApplyCmd;
import com.fci.fin.dto.mall.MallPayDtos.MockPayVO;
import com.fci.fin.dto.mall.MallPayDtos.PayStatusVO;
import com.fci.fin.service.MallPayService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 顾客端支付与发票接口（P1–P4），网关 /api/fin/m/**。
 */
@RestController
@RequestMapping("/m")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('MALL_MEMBER')")
@Tag(name = "顾客端-支付与发票")
public class FinMallController {

	private final MallPayService mallPayService;

	private final CurrentMemberResolver currentMember;

	@PostMapping("/payments/{payNo}:mock-success")
	@Operation(summary = "P1 演示支付（走支付回调主链：支付成功 → 订单待拣货/待自提）")
	public ApiResult<MockPayVO> mockSuccess(@PathVariable String payNo) {
		return ApiResult.ok(mallPayService.mockSuccess(currentMember.requireId(), payNo));
	}

	@GetMapping("/payments/{payNo}")
	@Operation(summary = "P2 支付单状态查询")
	public ApiResult<PayStatusVO> payStatus(@PathVariable String payNo) {
		return ApiResult.ok(mallPayService.payStatus(currentMember.requireId(), payNo));
	}

	@GetMapping("/invoices/eligible-orders")
	@Operation(summary = "P3 可开票订单（已完成且未开票，最多 5 条）")
	public ApiResult<List<InvoiceEligibleVO>> eligibleOrders() {
		return ApiResult.ok(mallPayService.eligibleOrders(currentMember.requireId()));
	}

	@PostMapping("/invoices")
	@Operation(summary = "P4 申请开票（个人/企业抬头）")
	public ApiResult<InvoiceApplyVO> applyInvoice(@RequestBody MallInvoiceApplyCmd cmd) {
		return ApiResult.ok(mallPayService.applyInvoice(currentMember.requireId(), cmd));
	}

}