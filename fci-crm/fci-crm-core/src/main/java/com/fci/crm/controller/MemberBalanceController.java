package com.fci.crm.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.crm.dto.BalanceDtos.BalancePayCmd;
import com.fci.crm.dto.BalanceDtos.BalanceRecordQuery;
import com.fci.crm.dto.BalanceDtos.BalanceRecordVO;
import com.fci.crm.dto.BalanceDtos.BalanceRefundCmd;
import com.fci.crm.dto.BalanceDtos.BalanceVO;
import com.fci.crm.dto.BalanceDtos.RechargeCmd;
import com.fci.crm.service.MemberBalanceService;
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
import org.springframework.web.bind.annotation.RestController;

/**
 * 会员储值余额接口（REQ-MEMBER-005）。
 */
@RestController
@RequestMapping("/members")
@RequiredArgsConstructor
@Tag(name = "会员经营-储值余额")
public class MemberBalanceController {

	private final MemberBalanceService memberBalanceService;

	@PostMapping("/{id}/balance/recharge")
	@PreAuthorize("hasAuthority('member:manage')")
	@Operation(summary = "储值充值（含赠送，ref_no 幂等）")
	public ApiResult<BalanceVO> recharge(@Parameter(description = "会员ID", example = "1") @PathVariable Long id,
			@Valid @RequestBody RechargeCmd cmd) {
		return ApiResult.ok(memberBalanceService.recharge(id, cmd));
	}

	@GetMapping("/{id}/balance")
	@PreAuthorize("hasAuthority('member:view')")
	@Operation(summary = "储值账户查询")
	public ApiResult<BalanceVO> balance(@Parameter(description = "会员ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(memberBalanceService.getBalance(id));
	}

	@GetMapping("/{id}/balance/records")
	@PreAuthorize("hasAuthority('member:view')")
	@Operation(summary = "储值流水分页")
	public ApiResult<PageResult<BalanceRecordVO>> records(
			@Parameter(description = "会员ID", example = "1") @PathVariable Long id, BalanceRecordQuery query) {
		return ApiResult.ok(memberBalanceService.pageRecords(id, query));
	}

	@PostMapping("/{id}/balance/pay")
	@PreAuthorize("hasAuthority('member:manage')")
	@Operation(summary = "储值余额支付扣款（余额不足拒绝，ref_no 幂等）")
	public ApiResult<BalanceVO> pay(@Parameter(description = "会员ID", example = "1") @PathVariable Long id,
			@Valid @RequestBody BalancePayCmd cmd) {
		return ApiResult.ok(memberBalanceService.pay(id, cmd));
	}

	@PostMapping("/{id}/balance/refund")
	@PreAuthorize("hasAuthority('member:manage')")
	@Operation(summary = "储值退款回冲（ref_no 幂等）")
	public ApiResult<BalanceVO> refund(@Parameter(description = "会员ID", example = "1") @PathVariable Long id,
			@Valid @RequestBody BalanceRefundCmd cmd) {
		return ApiResult.ok(memberBalanceService.refund(id, cmd));
	}

}