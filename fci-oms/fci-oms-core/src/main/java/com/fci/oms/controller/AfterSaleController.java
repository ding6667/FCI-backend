package com.fci.oms.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.oms.dto.AfterSaleCreateCmd;
import com.fci.oms.dto.AfterSaleHandleCmd;
import com.fci.oms.dto.AfterSaleTicketVO;
import com.fci.oms.dto.CompensationCreateCmd;
import com.fci.oms.dto.CompensationVO;
import com.fci.oms.dto.RefundApplyCmd;
import com.fci.oms.dto.RefundRecordVO;
import com.fci.oms.service.AfterSaleService;
import com.fci.oms.service.CompensationService;
import com.fci.oms.service.RefundService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 售后、退款与赔付接口（UC-OMS-009/010、BR-17/22/23/24/25/26/31）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "售后")
public class AfterSaleController {

	private final AfterSaleService afterSaleService;

	private final RefundService refundService;

	private final CompensationService compensationService;

	@PostMapping("/after-sales")
	@Operation(summary = "创建售后工单（BR-23 时限、BR-24 坏果占比、BR-25 快赔）")
	public ApiResult<String> createTicket(@Valid @RequestBody AfterSaleCreateCmd cmd) {
		return ApiResult.ok(afterSaleService.create(cmd));
	}

	@GetMapping("/after-sales")
	@Operation(summary = "售后工单分页（storeId/status/memberId 任一过滤）")
	public ApiResult<PageResult<AfterSaleTicketVO>> listTickets(@RequestParam(required = false) Long storeId,
			@RequestParam(required = false) Byte status, @RequestParam(required = false) Long memberId,
			@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size) {
		Page<AfterSaleTicketVO> data = afterSaleService.list(storeId, status, memberId, page - 1, size);
		return ApiResult.ok(PageResult.of(data.getContent(), data.getTotalElements(), page, size));
	}

	@GetMapping("/after-sales/{ticketNo}")
	@Operation(summary = "售后工单详情")
	public ApiResult<AfterSaleTicketVO> getTicket(@PathVariable String ticketNo) {
		return ApiResult.ok(afterSaleService.getByTicketNo(ticketNo));
	}

	@PostMapping("/after-sales/{ticketNo}/handle")
	@Operation(summary = "处理工单（受理/提交/完结/驳回/关闭）")
	public ApiResult<AfterSaleTicketVO> handleTicket(@PathVariable String ticketNo,
			@Valid @RequestBody AfterSaleHandleCmd cmd) {
		return ApiResult.ok(afterSaleService.handle(ticketNo, cmd));
	}

	@PostMapping("/refunds")
	@Operation(summary = "发起退款（BR-26 幂等、BR-22 退券、BR-31 扣积分）")
	public ApiResult<String> applyRefund(@Valid @RequestBody RefundApplyCmd cmd) {
		return ApiResult.ok(refundService.apply(cmd));
	}

	@GetMapping("/refunds/{refundNo}")
	@Operation(summary = "退款单详情")
	public ApiResult<RefundRecordVO> getRefund(@PathVariable String refundNo) {
		return ApiResult.ok(refundService.getByRefundNo(refundNo));
	}

	@GetMapping("/refunds/order/{orderId}")
	@Operation(summary = "订单退款流水")
	public ApiResult<List<RefundRecordVO>> listRefunds(@PathVariable Long orderId) {
		return ApiResult.ok(refundService.listByOrder(orderId));
	}

	@PostMapping("/refunds/{refundNo}/finish")
	@Operation(summary = "退款结果回写（平台回调/人工登记）")
	public ApiResult<Void> finishRefund(@PathVariable String refundNo, @RequestParam Byte refundStatus,
			@RequestParam(required = false) String platformRefundNo,
			@RequestParam(required = false) String failReason) {
		refundService.finish(refundNo, refundStatus, platformRefundNo, failReason);
		return ApiResult.ok();
	}

	@PostMapping("/compensations")
	@Operation(summary = "创建赔付单（BR-21/24/25，超标准须审批 OMS_010）")
	public ApiResult<String> createCompensation(@Valid @RequestBody CompensationCreateCmd cmd) {
		return ApiResult.ok(compensationService.create(cmd));
	}

	@GetMapping("/compensations/{compNo}")
	@Operation(summary = "赔付单详情")
	public ApiResult<CompensationVO> getCompensation(@PathVariable String compNo) {
		return ApiResult.ok(compensationService.getByCompNo(compNo));
	}

	@PostMapping("/compensations/{compNo}/issue")
	@Operation(summary = "执行发放（0-待发放→1-已发放）")
	public ApiResult<Void> issueCompensation(@PathVariable String compNo) {
		compensationService.issue(compNo);
		return ApiResult.ok();
	}

}
