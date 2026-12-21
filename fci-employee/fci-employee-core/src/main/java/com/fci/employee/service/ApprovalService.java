package com.fci.employee.service;

import com.fci.employee.dto.query.ApprovalQuery;
import com.fci.employee.dto.vo.ApprovalResult;
import com.fci.employee.dto.cmd.ApprovalSubmitCmd;
import com.fci.employee.dto.vo.ApprovalVO;
import com.fci.employee.api.dto.ApprovalBrief;
import com.fci.common.api.PageResult;

/**
 * 敏感操作审批服务，对应设计契约 C-SVC-APR@1。
 *
 * @author fci
 */
public interface ApprovalService {

	/**
	 * 提交审批。同 bizType+bizId 已存在待审单时幂等返回原单号；额度内自动通过。
	 * @param cmd 提交入参
	 * @return 审批单号
	 */
	String submit(ApprovalSubmitCmd cmd);

	/**
	 * 裁决审批单，仅允许从待审状态一次性流转；重复裁决幂等返回。
	 * @param approvalNo 审批单号
	 * @param result 裁决结果
	 * @param remark 审批意见，驳回时必填
	 * @param approverEmpId 裁决人员工ID
	 */
	void decide(String approvalNo, ApprovalResult result, String remark, Long approverEmpId);

	/**
	 * 只读校验：该业务单据是否已审批通过。
	 * @param bizType 业务类型
	 * @param bizId 业务单据ID
	 * @return 是否已通过
	 */
	boolean checkApproved(String bizType, Long bizId);

	/**
	 * 只读校验：指定审批单号是否已审批通过。供跨模块按单号横切接入校验。
	 * @param approvalNo 审批单号
	 * @return 是否已通过；单号不存在或未通过返回 false
	 */
	boolean checkApprovedByNo(String approvalNo);

	/**
	 * 按审批单号查询审批记录摘要（主键 id + 结论 approveResult）；单号不存在返回 null。
	 * @param approvalNo 审批单号
	 * @return 审批记录摘要或 null
	 */
	ApprovalBrief getApprovalBrief(String approvalNo);

	/**
	 * 审批单分页查询
	 * @param query 查询条件
	 * @return 分页结果
	 */
	PageResult<ApprovalVO> pageApprovals(ApprovalQuery query);

}