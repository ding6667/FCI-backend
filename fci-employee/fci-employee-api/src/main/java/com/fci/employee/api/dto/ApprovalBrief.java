package com.fci.employee.api.dto;

/**
 * 审批记录摘要（供跨模块按审批单号解析审批主键与结论）。
 *
 * @param id            审批记录主键
 * @param approvalNo    审批单号
 * @param approveResult 审批结论：0-待审 1-通过 2-驳回 3-撤回
 * @param bizType       业务类型
 * @param bizId         业务单据ID（内部提交单为 0）
 */
public record ApprovalBrief(Long id, String approvalNo, Integer approveResult, String bizType, Long bizId) {
}