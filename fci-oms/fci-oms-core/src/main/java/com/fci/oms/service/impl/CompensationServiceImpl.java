package com.fci.oms.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.common.api.ApiResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.crm.dto.MemberDtos.PointsChangeCmd;
import com.fci.employee.api.service.RemoteEmployeeService;
import com.fci.fin.dto.PaymentDtos.FinRefundCmd;
import com.fci.fin.dto.PaymentDtos.PaymentVO;
import com.fci.oms.constant.OmsConstants;
import com.fci.oms.dto.CompensationCreateCmd;
import com.fci.oms.dto.CompensationVO;
import com.fci.oms.entity.TAfterSaleTicket;
import com.fci.oms.entity.TCompensation;
import com.fci.oms.entity.TOrder;
import com.fci.oms.remote.CrmRemoteClient;
import com.fci.oms.remote.FinRemoteClient;
import com.fci.oms.repository.AfterSaleTicketRepository;
import com.fci.oms.repository.CompensationRepository;
import com.fci.oms.repository.OrderRepository;
import com.fci.oms.security.OperatorContext;
import com.fci.oms.service.CompensationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 赔付与补偿发放实现（REQ-ORDER-010、BR-21 超时赔付、BR-24 坏果赔付、BR-25 快赔）。
 *
 * <p>
 * 发放时真实执行副作用：现金走 FIN 原路退款、积分走 CRM addPoints（负数退扣/正数赠送）；
 * 补偿券因 CRM 契约暂无 issueCoupon、补发因 OMP/PUR 无内部端点而降级仅记录；超标审批经
 * employee 审批中心 checkApproved 真实校验，未通过阻断发放、不可达降级记录待人工。所有跨域调用
 * try-catch 降级、不阻断工单推进。
 * </p>
 *
 * @author fci
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CompensationServiceImpl implements CompensationService {

	private final CompensationRepository compensationRepository;

	private final AfterSaleTicketRepository afterSaleTicketRepository;

	private final OrderRepository orderRepository;

	private final FinRemoteClient finRemoteClient;

	private final CrmRemoteClient crmRemoteClient;

	private final RemoteEmployeeService remoteEmployeeService;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public String create(CompensationCreateCmd cmd) {
		TAfterSaleTicket ticket = afterSaleTicketRepository.findById(cmd.getTicketId())
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "售后工单不存在：" + cmd.getTicketId()));
		TOrder order = orderRepository.findById(ticket.getOrderId())
			.orElseThrow(() -> new BizException(OmsConstants.ERR_ORDER_NOT_FOUND, "订单不存在：" + ticket.getOrderId()));

		// 幂等：以 (ticketId, compType) 判重，重复点击不产生第二笔赔付
		byte compType = cmd.getCompType().byteValue();
		Optional<TCompensation> existing = compensationRepository.findByTicketId(cmd.getTicketId()).stream()
			.filter(c -> c.getIsDeleted() == 0 && c.getCompType() == compType)
			.findFirst();
		if (existing.isPresent()) {
			return existing.get().getCompNo();
		}

		BigDecimal standard = standardAmount(cmd.getReasonCode(), ticket, order);
		BigDecimal amount = cmd.getCompAmount() == null ? BigDecimal.ZERO : cmd.getCompAmount();
		BigDecimal diff = amount.subtract(standard);
		Long approvalId = ticket.getApprovalId();
		if (diff.compareTo(BigDecimal.ZERO) > 0) {
			// BR-07：超标赔付须审批，携带审批单时经 employee 审批中心真实校验；未通过阻断发放、保持待审批
			ApprovalDecision decision = checkApproval(approvalId);
			if (decision == ApprovalDecision.REJECTED) {
				log.warn("超标赔付审批未通过，保持待审批并阻断发放 approvalId={} ticket={}", approvalId, cmd.getTicketId());
			}
			else if (decision == ApprovalDecision.UNAVAILABLE || decision == ApprovalDecision.NO_APPROVAL) {
				log.warn("赔付超出标准应赔额（标准={}，申请={}），审批不可用，降级记录待人工审批 ticket={}", standard, amount,
						cmd.getTicketId());
			}
		}

		Instant now = Instant.now();
		TCompensation comp = new TCompensation();
		comp.setCompNo(nextCompNo());
		comp.setTicketId(cmd.getTicketId());
		comp.setOrderId(ticket.getOrderId());
		comp.setMemberId(ticket.getMemberId());
		comp.setCompType(compType);
		comp.setCompAmount(amount);
		comp.setCouponId(cmd.getCouponId());
		comp.setPoints(cmd.getPoints() == null ? 0 : cmd.getPoints());
		comp.setReasonCode(cmd.getReasonCode());
		comp.setStandardAmount(standard);
		comp.setDiffFromStandard(diff);
		comp.setApprovalId(approvalId);
		comp.setOperatorEmpId(OperatorContext.currentEmpId());
		comp.setOccurTime(now);
		comp.setStatus(OmsConstants.COMP_WAIT);
		comp.setCreateTime(now);
		comp.setUpdateTime(now);
		comp.setIsDeleted((byte) 0);
		compensationRepository.save(comp);
		return comp.getCompNo();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void issue(String compNo) {
		TCompensation comp = requireComp(compNo);
		if (comp.getStatus() != OmsConstants.COMP_WAIT) {
			throw new BizException(ErrorCode.COMMON_409, "仅待发放赔付单可发放：" + comp.getStatus());
		}
		// 携带审批单的补偿发放前复核审批结论：未通过阻断发放、保持待发放；不可达降级继续
		if (comp.getApprovalId() != null) {
			ApprovalDecision decision = checkApproval(comp.getApprovalId());
			if (decision == ApprovalDecision.REJECTED) {
				log.warn("超标赔付审批未通过，阻断发放、保持待发放 compNo={} approvalId={}", comp.getCompNo(),
						comp.getApprovalId());
				return;
			}
			if (decision == ApprovalDecision.UNAVAILABLE) {
				log.warn("审批中心不可达，降级记录待人工并继续发放 compNo={}", comp.getCompNo());
			}
		}
		TAfterSaleTicket ticket = afterSaleTicketRepository.findById(comp.getTicketId()).orElse(null);
		TOrder order = orderRepository.findById(comp.getOrderId()).orElse(null);

		boolean issued = true;
		switch (comp.getCompType()) {
			case OmsConstants.COMP_CASH -> issued = refundCash(comp, order);
			case OmsConstants.COMP_POINTS -> issued = changePoints(comp);
			// CRM 契约暂无 issueCoupon：记录券模板待人工发放，不阻断工单推进
			case OmsConstants.COMP_COUPON -> log.warn("CRM 契约暂无 issueCoupon，补偿券记待发 compNo={}，couponId={}",
					comp.getCompNo(), comp.getCouponId());
			// 补发商品依赖 OMP/PUR 域未暴露内部端点，降级记录
			case OmsConstants.COMP_RESEND -> log.warn("补发商品无可用内部端点，降级记录 compNo={}", comp.getCompNo());
			default -> log.warn("未知补偿方式 compType={}，降级记录 compNo={}", comp.getCompType(), comp.getCompNo());
		}

		Instant now = Instant.now();
		if (issued) {
			comp.setStatus(OmsConstants.COMP_ISSUED);
			if (ticket != null) {
				ticket.setFinalAmount(comp.getCompAmount() == null ? BigDecimal.ZERO : comp.getCompAmount());
				ticket.setStatus(OmsConstants.TICKET_WAIT_CONFIRM);
				ticket.setUpdateTime(now);
				afterSaleTicketRepository.save(ticket);
			}
		}
		else {
			log.warn("赔付资金动作未完成，保持待发放 compNo={}", comp.getCompNo());
		}
		comp.setOccurTime(now);
		comp.setUpdateTime(now);
		compensationRepository.save(comp);
	}

	private boolean refundCash(TCompensation comp, TOrder order) {
		try {
			String payNo = null;
			if (order != null && StrUtil.isNotBlank(order.getOrderNo())) {
				try {
					PaymentVO payment = finRemoteClient.getPayment(order.getOrderNo());
					if (payment != null) {
						payNo = payment.getPayNo();
					}
				}
				catch (RuntimeException ex) {
					log.warn("查询支付流水失败，降级以订单号作 payNo compNo={}", comp.getCompNo(), ex);
				}
				if (StrUtil.isBlank(payNo)) {
					payNo = order.getOrderNo();
				}
			}
			if (StrUtil.isBlank(payNo)) {
				log.warn("无支付流水号，无法原路退款，降级记录 compNo={}", comp.getCompNo());
				return false;
			}
			FinRefundCmd refundCmd = new FinRefundCmd();
			refundCmd.setPayNo(payNo);
			refundCmd.setAmount(comp.getCompAmount() == null ? BigDecimal.ZERO : comp.getCompAmount());
			refundCmd.setIdempotentKey("COMP-" + comp.getTicketId() + "-" + comp.getCompType());
			String refundNo = finRemoteClient.refund(refundCmd);
			log.info("赔付原路退款成功 compNo={} refundNo={} amount={}", comp.getCompNo(), refundNo, refundCmd.getAmount());
			return true;
		}
		catch (RuntimeException ex) {
			log.warn("赔付原路退款调用 FIN 失败，降级保持待发放 compNo={}", comp.getCompNo(), ex);
			return false;
		}
	}

	private boolean changePoints(TCompensation comp) {
		try {
			PointsChangeCmd cmd = new PointsChangeCmd();
			// 负数为退还/扣回积分，正数为赠送积分（BR-31/BR-24）
			cmd.setPointsChange(comp.getPoints() == null ? 0 : comp.getPoints());
			cmd.setChangeType(6);
			cmd.setSource("COMPENSATION");
			cmd.setRefNo(comp.getCompNo());
			cmd.setRemark("售后赔付积分变动");
			crmRemoteClient.addPoints(comp.getMemberId(), cmd);
			log.info("赔付积分变动成功 compNo={} points={}", comp.getCompNo(), cmd.getPointsChange());
			return true;
		}
		catch (RuntimeException ex) {
			log.warn("赔付积分变动调用 CRM 失败，降级保持待发放 compNo={}", comp.getCompNo(), ex);
			return false;
		}
	}

	@Override
	public CompensationVO getByCompNo(String compNo) {
		return toVO(requireComp(compNo));
	}

	private BigDecimal standardAmount(String reasonCode, TAfterSaleTicket ticket, TOrder order) {
		if (StrUtil.isBlank(reasonCode)) {
			return BigDecimal.ZERO;
		}
		return switch (reasonCode) {
			// BR-21：超时赔付标准=运费全额退还
			case "TIMEOUT" -> order.getFreightAmount() == null ? BigDecimal.ZERO : order.getFreightAmount();
			// BR-24：坏果赔付标准=商品金额×问题占比
			case "BAD_FRUIT" -> order.getGoodsAmount()
				.multiply(ticket.getIssueRatio() == null ? BigDecimal.ZERO : ticket.getIssueRatio())
				.setScale(2, RoundingMode.HALF_UP);
			// 缺重退差：以工单核定金额为准
			case "SHORT_WEIGHT" -> ticket.getApprovedAmount() == null ? BigDecimal.ZERO : ticket.getApprovedAmount();
			// 破损赔付标准=工单核定金额
			case "DAMAGE" -> ticket.getApprovedAmount() == null ? BigDecimal.ZERO : ticket.getApprovedAmount();
			default -> BigDecimal.ZERO;
		};
	}

	/**
	 * 查询 employee 审批中心审批结论：{@code true} 通过、{@code false} 未通过；跨域不可达降级为待人工。
	 */
	private ApprovalDecision checkApproval(Long approvalId) {
		if (approvalId == null) {
			return ApprovalDecision.NO_APPROVAL;
		}
		try {
			ApiResult<Boolean> result = remoteEmployeeService.checkApproved(String.valueOf(approvalId));
			boolean approved = result != null && ApiResult.SUCCESS_CODE.equals(result.getCode())
					&& Boolean.TRUE.equals(result.getData());
			return approved ? ApprovalDecision.APPROVED : ApprovalDecision.REJECTED;
		}
		catch (RuntimeException ex) {
			log.warn("审批中心不可达，降级记录待人工审批 approvalId={}", approvalId, ex);
			return ApprovalDecision.UNAVAILABLE;
		}
	}

	private TCompensation requireComp(String compNo) {
		if (StrUtil.isBlank(compNo)) {
			throw new BizException(ErrorCode.COMMON_400, "赔付单号不能为空");
		}
		return compensationRepository.findByCompNo(compNo)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "赔付单不存在：" + compNo));
	}

	private String nextCompNo() {
		return "CP" + System.currentTimeMillis() + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
	}

	private CompensationVO toVO(TCompensation comp) {
		CompensationVO vo = new CompensationVO();
		vo.setId(comp.getId());
		vo.setCompNo(comp.getCompNo());
		vo.setTicketId(comp.getTicketId());
		vo.setOrderId(comp.getOrderId());
		vo.setMemberId(comp.getMemberId());
		vo.setCompType(comp.getCompType());
		vo.setCompAmount(comp.getCompAmount());
		vo.setCouponId(comp.getCouponId());
		vo.setMemberCouponId(comp.getMemberCouponId());
		vo.setPoints(comp.getPoints());
		vo.setReasonCode(comp.getReasonCode());
		vo.setStandardAmount(comp.getStandardAmount());
		vo.setDiffFromStandard(comp.getDiffFromStandard());
		vo.setApprovalId(comp.getApprovalId());
		vo.setOperatorEmpId(comp.getOperatorEmpId());
		vo.setOccurTime(comp.getOccurTime());
		vo.setStatus(comp.getStatus());
		return vo;
	}

	/** 超标审批校验结论：通过 / 未通过 / 跨域不可达 / 未携带审批单。 */
	private enum ApprovalDecision {
		APPROVED, REJECTED, UNAVAILABLE, NO_APPROVAL
	}

}
