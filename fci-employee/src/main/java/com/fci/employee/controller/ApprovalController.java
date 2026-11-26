package com.fci.employee.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fci.common.api.ApiResult;
import com.fci.employee.security.OperatorContext;
import com.fci.employee.dto.ApprovalQuery;
import com.fci.employee.dto.ApprovalSubmitCmd;
import com.fci.employee.dto.ApprovalVO;
import com.fci.employee.dto.DecideCmd;
import com.fci.employee.service.ApprovalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 敏感操作审批中心接口（design.md §2.2 C-REST@1 #19～#22）
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "审批中心")
public class ApprovalController {

	private final ApprovalService approvalService;

	@PostMapping("/approvals")
	@PreAuthorize("hasAuthority('approval:submit')")
	@Operation(summary = "提交审批")
	public ApiResult<String> submit(@Valid @RequestBody ApprovalSubmitCmd cmd) {
		return ApiResult.ok(approvalService.submit(cmd));
	}

	@PostMapping("/approvals/{approvalNo}:decide")
	@PreAuthorize("hasAuthority('approval:decide')")
	@Operation(summary = "裁决审批单")
	public ApiResult<Void> decide(@PathVariable String approvalNo, @Valid @RequestBody DecideCmd cmd) {
		approvalService.decide(approvalNo, cmd.getResult(), cmd.getRemark(), currentEmpId());
		return ApiResult.ok();
	}

	@GetMapping("/approvals:check")
	@Operation(summary = "审批通过校验")
	public ApiResult<Boolean> check(@RequestParam String bizType, @RequestParam Long bizId) {
		return ApiResult.ok(approvalService.checkApproved(bizType, bizId));
	}

	@GetMapping("/approvals/page")
	@PreAuthorize("hasAuthority('approval:list')")
	@Operation(summary = "审批单分页查询")
	public ApiResult<Page<ApprovalVO>> page(ApprovalQuery query) {
		return ApiResult.ok(approvalService.pageApprovals(query));
	}

	private Long currentEmpId() {
		return OperatorContext.currentEmpId();
	}

}