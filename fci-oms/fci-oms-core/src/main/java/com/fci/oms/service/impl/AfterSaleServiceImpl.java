package com.fci.oms.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.oms.constant.OmsConstants;
import com.fci.oms.dto.AfterSaleCreateCmd;
import com.fci.oms.dto.AfterSaleHandleCmd;
import com.fci.oms.dto.AfterSaleTicketVO;
import com.fci.oms.entity.TAfterSaleTicket;
import com.fci.oms.entity.TOrder;
import com.fci.oms.entity.TOrderStatusLog;
import com.fci.oms.repository.AfterSaleTicketRepository;
import com.fci.oms.repository.OrderRepository;
import com.fci.oms.repository.OrderStatusLogRepository;
import com.fci.oms.security.OperatorContext;
import com.fci.oms.service.AfterSaleService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 售后工单实现（REQ-ORDER-008、UC-OMS-009/010、BR-17 状态流转、BR-23 处理时限、
 * BR-24 坏果占比核算、BR-25 快赔免凭证）。
 *
 * <p>
 * 定责批次/供应商追溯依赖 STK 批次与 PUR 采购域接口，超额赔付审批走 employee 审批中心，均 TODO 占位。
 * </p>
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class AfterSaleServiceImpl implements AfterSaleService {

	private final AfterSaleTicketRepository afterSaleTicketRepository;

	private final OrderRepository orderRepository;

	private final OrderStatusLogRepository orderStatusLogRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public String create(AfterSaleCreateCmd cmd) {
		TOrder order = orderRepository.findById(cmd.getOrderId())
			.orElseThrow(() -> new BizException(OmsConstants.ERR_ORDER_NOT_FOUND, "订单不存在：" + cmd.getOrderId()));
		if (order.getStatus() == OmsConstants.ORDER_UNPAID || order.getStatus() == OmsConstants.ORDER_CANCELLED) {
			throw new BizException(OmsConstants.ERR_ORDER_STATUS_INVALID, "当前订单状态不可发起售后：" + order.getStatus());
		}
		Instant now = Instant.now();
		TAfterSaleTicket ticket = new TAfterSaleTicket();
		ticket.setTicketNo(nextTicketNo());
		ticket.setOrderId(order.getId());
		ticket.setOrderItemId(cmd.getOrderItemId());
		ticket.setMemberId(order.getMemberId());
		ticket.setStoreId(order.getStoreId());
		ticket.setType(cmd.getType().byteValue());
		ticket.setSourceChannel(cmd.getSourceChannel() == null ? OmsConstants.TICKET_SRC_ONLINE : cmd.getSourceChannel().byteValue());
		ticket.setApplyReason(cmd.getApplyReason());
		ticket.setIssueRatio(cmd.getIssueRatio());
		ticket.setEvidenceJson(cmd.getEvidenceJson());
		ticket.setExpectAmount(cmd.getExpectAmount());
		ticket.setApprovedAmount(BigDecimal.ZERO);
		ticket.setFinalAmount(BigDecimal.ZERO);
		// BR-24：坏果占比 × 订单金额作为核定基数
		if (cmd.getIssueRatio() != null && cmd.getIssueRatio().compareTo(BigDecimal.ZERO) > 0) {
			ticket.setApprovedAmount(order.getGoodsAmount().multiply(cmd.getIssueRatio())
				.setScale(2, java.math.RoundingMode.HALF_UP));
		}
		// BR-25：快赔免凭证（到店/客服渠道且金额不超过上限）
		if ((cmd.getSourceChannel() == null || cmd.getSourceChannel() == OmsConstants.TICKET_SRC_INSTORE
				|| cmd.getSourceChannel() == OmsConstants.TICKET_SRC_CALLOUT)
				&& cmd.getExpectAmount() != null
				&& cmd.getExpectAmount().compareTo(BigDecimal.valueOf(OmsConstants.FAST_TRACK_MAX_AMOUNT)) <= 0) {
			ticket.setFastTrackFlag((byte) 1);
		}
		else {
			ticket.setFastTrackFlag((byte) 0);
		}
		// TODO(CRM 会员域)：受理时会员信用分快照
		// BR-23：处理时限（线上=签收后24h；线下=当日营业结束）
		if (order.getArriveTime() != null && cmd.getSourceChannel() != null
				&& cmd.getSourceChannel() != OmsConstants.TICKET_SRC_INSTORE) {
			ticket.setDeadline(order.getArriveTime().plus(Duration.ofHours(24)));
		}
		else {
			ticket.setDeadline(LocalDateTime.now(ZoneId.of("Asia/Shanghai")).toLocalDate().plusDays(1)
				.atTime(0, 0).atZone(ZoneId.of("Asia/Shanghai")).toInstant());
		}
		ticket.setStatus(OmsConstants.TICKET_WAIT_ACCEPT);
		ticket.setCreateTime(now);
		ticket.setUpdateTime(now);
		ticket.setIsDeleted((byte) 0);
		afterSaleTicketRepository.save(ticket);

		if (order.getStatus() != OmsConstants.ORDER_AFTER_SALE) {
			byte from = order.getStatus();
			order.setStatus(OmsConstants.ORDER_AFTER_SALE);
			order.setUpdateTime(now);
			orderRepository.save(order);
			appendLog(order, from, OmsConstants.ORDER_AFTER_SALE, "AFTER_SALE_CREATE", (byte) 1,
					OperatorContext.currentEmpId(), ticket.getTicketNo());
		}
		return ticket.getTicketNo();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public AfterSaleTicketVO handle(String ticketNo, AfterSaleHandleCmd cmd) {
		TAfterSaleTicket ticket = requireTicket(ticketNo);
		Long operatorId = OperatorContext.currentEmpId();
		Integer action = cmd.getAction();
		if (action == null) {
			throw new BizException(ErrorCode.COMMON_400, "处理动作不能为空");
		}
		switch (action) {
			case 1 -> {
				if (ticket.getStatus() != OmsConstants.TICKET_WAIT_ACCEPT) {
					throw new BizException(OmsConstants.ERR_TICKET_STATUS_INVALID, "仅待受理工单可受理");
				}
				ticket.setStatus(OmsConstants.TICKET_PROCESSING);
				ticket.setHandlerEmpId(operatorId);
			}
			case 2 -> {
				if (ticket.getStatus() != OmsConstants.TICKET_PROCESSING) {
					throw new BizException(OmsConstants.ERR_TICKET_STATUS_INVALID, "仅处理中工单可提交结果");
				}
				if (cmd.getApprovedAmount() != null) {
					ticket.setApprovedAmount(cmd.getApprovedAmount());
				}
				ticket.setStatus(OmsConstants.TICKET_WAIT_CONFIRM);
			}
			case 3 -> {
				if (ticket.getStatus() != OmsConstants.TICKET_WAIT_CONFIRM
						&& ticket.getStatus() != OmsConstants.TICKET_PROCESSING) {
					throw new BizException(OmsConstants.ERR_TICKET_STATUS_INVALID, "当前状态不可完结：" + ticket.getStatus());
				}
				if (cmd.getFinalAmount() != null) {
					ticket.setFinalAmount(cmd.getFinalAmount());
				}
				ticket.setResponsibility(cmd.getResponsibility());
				ticket.setBatchId(cmd.getBatchId());
				ticket.setSupplierId(cmd.getSupplierId());
				ticket.setVisitResult(cmd.getRemark());
				ticket.setStatus(OmsConstants.TICKET_FINISHED);
				// 超额赔付须审批（TODO(employee 审批中心)：审批通过回传 approvalId）
				if (cmd.getFinalAmount() != null
						&& cmd.getFinalAmount().compareTo(ticket.getApprovedAmount()) > 0) {
					// TODO(employee 审批中心)：提交超额赔付审批，回写 approvalId
					ticket.setApprovalId(cmd.getApprovalId());
				}
				// 定责：TODO(STK 批次追溯/PUR 采购域) 反查批次与供应商
			}
			case 4 -> {
				if (ticket.getStatus() == OmsConstants.TICKET_FINISHED
						|| ticket.getStatus() == OmsConstants.TICKET_CLOSED) {
					throw new BizException(OmsConstants.ERR_TICKET_STATUS_INVALID, "已完结/已关闭工单不可驳回");
				}
				ticket.setStatus(OmsConstants.TICKET_REJECTED);
				ticket.setVisitResult(cmd.getRemark());
			}
			case 5 -> {
				ticket.setStatus(OmsConstants.TICKET_CLOSED);
				ticket.setVisitResult(cmd.getRemark());
			}
			default -> throw new BizException(ErrorCode.COMMON_400, "未知处理动作：" + cmd.getAction());
		}
		ticket.setUpdateTime(Instant.now());
		afterSaleTicketRepository.save(ticket);
		return toVO(ticket);
	}

	@Override
	public AfterSaleTicketVO getByTicketNo(String ticketNo) {
		return toVO(requireTicket(ticketNo));
	}

	@Override
	public Page<AfterSaleTicketVO> list(Long storeId, Byte status, Long memberId, int page, int size) {
		PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.max(size, 1),
				Sort.by(Sort.Direction.DESC, "createTime"));
		Page<TAfterSaleTicket> data;
		if (memberId != null) {
			data = afterSaleTicketRepository.findByMemberId(memberId, pageRequest);
		}
		else if (storeId != null && status != null) {
			data = afterSaleTicketRepository.findByStoreIdAndStatus(storeId, status, pageRequest);
		}
		else if (storeId != null) {
			data = afterSaleTicketRepository.findByStoreId(storeId, pageRequest);
		}
		else if (status != null) {
			data = afterSaleTicketRepository.findByStatus(status, pageRequest);
		}
		else {
			data = afterSaleTicketRepository.findAll(pageRequest);
		}
		return data.map(this::toVO);
	}

	@Override
	public List<AfterSaleTicketVO> listTicketsByBatch(String batchNo) {
		if (StrUtil.isBlank(batchNo)) {
			return List.of();
		}
		return afterSaleTicketRepository.listByBatchNo(batchNo).stream().map(this::toVO).toList();
	}

	private TAfterSaleTicket requireTicket(String ticketNo) {
		if (StrUtil.isBlank(ticketNo)) {
			throw new BizException(ErrorCode.COMMON_400, "工单号不能为空");
		}
		return afterSaleTicketRepository.findByTicketNo(ticketNo)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "售后工单不存在：" + ticketNo));
	}

	private String nextTicketNo() {
		return "AS" + System.currentTimeMillis() + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
	}

	private void appendLog(TOrder order, Byte from, Byte to, String event, Byte operatorType, Long operatorId,
			String remark) {
		TOrderStatusLog logEntry = new TOrderStatusLog();
		logEntry.setOrderId(order.getId());
		logEntry.setOrderNo(order.getOrderNo());
		logEntry.setFromStatus(from);
		logEntry.setToStatus(to);
		logEntry.setEvent(event);
		logEntry.setOperatorType(operatorType);
		logEntry.setOperatorId(operatorId);
		logEntry.setRemark(remark);
		logEntry.setCreateTime(Instant.now());
		orderStatusLogRepository.save(logEntry);
	}

	private AfterSaleTicketVO toVO(TAfterSaleTicket ticket) {
		AfterSaleTicketVO vo = new AfterSaleTicketVO();
		vo.setId(ticket.getId());
		vo.setTicketNo(ticket.getTicketNo());
		vo.setOrderId(ticket.getOrderId());
		vo.setOrderItemId(ticket.getOrderItemId());
		vo.setMemberId(ticket.getMemberId());
		vo.setStoreId(ticket.getStoreId());
		vo.setBatchId(ticket.getBatchId());
		vo.setSupplierId(ticket.getSupplierId());
		vo.setType(ticket.getType());
		vo.setSourceChannel(ticket.getSourceChannel());
		vo.setApplyReason(ticket.getApplyReason());
		vo.setIssueRatio(ticket.getIssueRatio());
		vo.setEvidenceJson(ticket.getEvidenceJson());
		vo.setExpectAmount(ticket.getExpectAmount());
		vo.setApprovedAmount(ticket.getApprovedAmount());
		vo.setFinalAmount(ticket.getFinalAmount());
		vo.setFastTrackFlag(ticket.getFastTrackFlag());
		vo.setMemberCreditScore(ticket.getMemberCreditScore());
		vo.setDeadline(ticket.getDeadline());
		vo.setHandlerEmpId(ticket.getHandlerEmpId());
		vo.setApprovalId(ticket.getApprovalId());
		vo.setVisitResult(ticket.getVisitResult());
		vo.setResponsibility(ticket.getResponsibility());
		vo.setStatus(ticket.getStatus());
		vo.setCreateTime(ticket.getCreateTime());
		return vo;
	}

}
