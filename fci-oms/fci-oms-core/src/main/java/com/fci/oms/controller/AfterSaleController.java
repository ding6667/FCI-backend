package com.fci.oms.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.oms.dto.AfterSaleCreateCmd;
import com.fci.oms.dto.AfterSaleHandleCmd;
import com.fci.oms.dto.AfterSaleTicketVO;
import com.fci.oms.dto.AssessCmd;
import com.fci.oms.dto.AssessResult;
import com.fci.oms.dto.CompensationCreateCmd;
import com.fci.oms.dto.CompensationVO;
import com.fci.oms.dto.RefundApplyCmd;
import com.fci.oms.dto.RefundRecordVO;
import com.fci.oms.service.AfterSaleService;
import com.fci.oms.service.CompensationService;
import com.fci.oms.service.RefundService;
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
	@PreAuthorize("hasAuthority('oms:after-sale:manage')")
	@Operation(summary = "创建售后工单（BR-23 时限、BR-24 坏果占比、BR-25 快赔）")
	public ApiResult<String> createTicket(@Valid @RequestBody AfterSaleCreateCmd cmd) {
		return ApiResult.ok(afterSaleService.create(cmd));
	}

	@GetMapping("/after-sales")
	@PreAuthorize("hasAuthority('oms:after-sale:view')")
	@Operation(summary = "售后工单分页（storeId/status/memberId 任一过滤）")
	public ApiResult<PageResult<AfterSaleTicketVO>> listTickets(
			@Parameter(description = "门店ID", example = "1") @RequestParam(required = false, defaultValue = "1") Long storeId,
			@Parameter(description = "工单状态：0-待受理 1-处理中 2-待顾客确认 3-已完结 4-已驳回 5-已关闭",
					example = "0") @RequestParam(required = false, defaultValue = "0") Integer status,
			@Parameter(description = "会员ID", example = "1") @RequestParam(required = false, defaultValue = "1") Long memberId,
			@Parameter(description = "页码", example = "1") @RequestParam(required = false, defaultValue = "1") int page,
			@Parameter(description = "每页条数", example = "10") @RequestParam(required = false, defaultValue = "10") int size) {
		Page<AfterSaleTicketVO> data = afterSaleService.list(storeId, status == null ? null : status.byteValue(), memberId, page - 1, size);
		return ApiResult.ok(PageResult.of(data.getContent(), data.getTotalElements(), page, size));
	}

	@GetMapping("/after-sales/{ticketNo}")
	@PreAuthorize("hasAuthority('oms:after-sale:view')")
	@Operation(summary = "售后工单详情")
	public ApiResult<AfterSaleTicketVO> getTicket(
			@Parameter(description = "售后工单号", example = "AS20261201001") @PathVariable String ticketNo) {
		return ApiResult.ok(afterSaleService.getByTicketNo(ticketNo));
	}

	@PostMapping("/after-sales/{ticketNo}/handle")
	@PreAuthorize("hasAuthority('oms:after-sale:manage')")
	@Operation(summary = "处理工单（受理/提交/完结/驳回/关闭）")
	public ApiResult<AfterSaleTicketVO> handleTicket(
			@Parameter(description = "售后工单号", example = "AS20261201001") @PathVariable String ticketNo,
			@Valid @RequestBody AfterSaleHandleCmd cmd) {
		return ApiResult.ok(afterSaleService.handle(ticketNo, cmd));
	}

	@PostMapping("/after-sales/{ticketId}/assess")
	@PreAuthorize("hasAuthority('oms:after-sale:manage')")
	@Operation(summary = "核定责任与赔付标准额（BR-24 占比、BR-25 快赔、BR-12 定责）")
	public ApiResult<AssessResult> assessTicket(
			@Parameter(description = "售后工单ID", example = "1") @PathVariable Long ticketId,
			@RequestBody(required = false) AssessCmd cmd) {
		return ApiResult.ok(afterSaleService.assess(ticketId, cmd));
	}

	@PostMapping("/after-sales/{ticketId}/close")
	@PreAuthorize("hasAuthority('oms:after-sale:manage')")
	@Operation(summary = "工单闭环与定责回写（无未完结工单则订单 8→6）")
	public ApiResult<Void> closeTicket(
			@Parameter(description = "售后工单ID", example = "1") @PathVariable Long ticketId,
			@Parameter(description = "处理结论", example = "顾客接受赔付") @RequestParam String result,
			@Parameter(description = "定责：SUPPLIER/STORE/LOGISTICS/CUSTOMER/FORCE", example = "SUPPLIER")
			@RequestParam String responsibility) {
		afterSaleService.closeTicket(ticketId, result, responsibility);
		return ApiResult.ok();
	}

	@PostMapping("/refunds")
	@PreAuthorize("hasAuthority('oms:after-sale:manage')")
	@Operation(summary = "发起退款（BR-26 幂等、BR-22 退券、BR-31 扣积分）")
	public ApiResult<String> applyRefund(@Valid @RequestBody RefundApplyCmd cmd) {
		return ApiResult.ok(refundService.apply(cmd));
	}

	@GetMapping("/refunds/{refundNo}")
	@PreAuthorize("hasAuthority('oms:after-sale:view')")
	@Operation(summary = "退款单详情")
	public ApiResult<RefundRecordVO> getRefund(
			@Parameter(description = "退款单号", example = "RF20261201001") @PathVariable String refundNo) {
		return ApiResult.ok(refundService.getByRefundNo(refundNo));
	}

	@GetMapping("/refunds/order/{orderId}")
	@PreAuthorize("hasAuthority('oms:after-sale:view')")
	@Operation(summary = "订单退款流水")
	public ApiResult<List<RefundRecordVO>> listRefunds(
			@Parameter(description = "订单ID", example = "1") @PathVariable Long orderId) {
		return ApiResult.ok(refundService.listByOrder(orderId));
	}

	@PostMapping("/refunds/{refundNo}/finish")
	@PreAuthorize("hasAuthority('oms:after-sale:manage')")
	@Operation(summary = "退款结果回写（平台回调/人工登记）")
	public ApiResult<Void> finishRefund(
			@Parameter(description = "退款单号", example = "RF20261201001") @PathVariable String refundNo,
			@Parameter(description = "退款状态：1-退款成功 2-退款失败 3-已退回处理 4-部分退款",
					example = "1") @RequestParam(required = false, defaultValue = "1") Integer refundStatus,
			@Parameter(description = "平台退款流水号",
					example = "PAYRF20261201001") @RequestParam(required = false, defaultValue = "PAYRF20261201001") String platformRefundNo,
			@Parameter(description = "失败原因", example = "") @RequestParam(required = false, defaultValue = "") String failReason) {
		refundService.finish(refundNo, refundStatus == null ? null : refundStatus.byteValue(), platformRefundNo, failReason);
		return ApiResult.ok();
	}

	@PostMapping("/compensations")
	@PreAuthorize("hasAuthority('oms:after-sale:manage')")
	@Operation(summary = "创建赔付单（BR-21/24/25，超标准须审批 OMS_010）")
	public ApiResult<String> createCompensation(@Valid @RequestBody CompensationCreateCmd cmd) {
		return ApiResult.ok(compensationService.create(cmd));
	}

	@GetMapping("/compensations/{compNo}")
	@PreAuthorize("hasAuthority('oms:after-sale:view')")
	@Operation(summary = "赔付单详情")
	public ApiResult<CompensationVO> getCompensation(
			@Parameter(description = "赔付单号", example = "CP20261201001") @PathVariable String compNo) {
		return ApiResult.ok(compensationService.getByCompNo(compNo));
	}

	@PostMapping("/compensations/{compNo}/issue")
	@PreAuthorize("hasAuthority('oms:after-sale:manage')")
	@Operation(summary = "执行发放（0-待发放→1-已发放）")
	public ApiResult<Void> issueCompensation(
			@Parameter(description = "赔付单号", example = "CP20261201002") @PathVariable String compNo) {
		compensationService.issue(compNo);
		return ApiResult.ok();
	}

}