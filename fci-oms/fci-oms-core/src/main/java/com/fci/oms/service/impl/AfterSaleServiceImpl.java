package com.fci.oms.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.crm.dto.MemberDtos.MemberSnapshotVO;
import com.fci.oms.constant.OmsConstants;
import com.fci.oms.dto.AfterSaleCreateCmd;
import com.fci.oms.dto.AfterSaleHandleCmd;
import com.fci.oms.dto.AfterSaleTicketVO;
import com.fci.oms.dto.AssessCmd;
import com.fci.oms.dto.AssessResult;
import com.fci.oms.entity.TAfterSaleTicket;
import com.fci.oms.entity.TOrder;
import com.fci.oms.entity.TOrderItem;
import com.fci.oms.entity.TOrderStatusLog;
import com.fci.oms.remote.CrmRemoteClient;
import com.fci.oms.repository.AfterSaleTicketRepository;
import com.fci.oms.repository.OrderItemRepository;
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
 * assess 依据订单/明细行占比核算标准应赔与快赔判据，信用分快照取 CRM（不可达则降级为非快赔）；
 * 责任批次本地回填明细行批次，供应商定责依赖 STK/PUR 域降级留空。closeTicket 无其他未完结工单时
 * 将订单 8-售后中 回退 6-已完成。
 * </p>
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class AfterSaleServiceImpl implements AfterSaleService {

	/** BR-25：高信用会员快赔的最低信用分。 */
	private static final int FAST_TRACK_CREDIT_MIN = 80;

	/** BR-25：快赔免凭证的标准额上限（元），与契约一致。 */
	private static final BigDecimal FAST_TRACK_STANDARD_MAX = new BigDecimal("15.00");

	private final AfterSaleTicketRepository afterSaleTicketRepository;

	private final OrderRepository orderRepository;

	private final OrderStatusLogRepository orderStatusLogRepository;

	private final OrderItemRepository orderItemRepository;

	private final CrmRemoteClient crmRemoteClient;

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

	@Override
	@Transactional(rollbackFor = Exception.class)
	public AssessResult assess(Long ticketId, AssessCmd cmd) {
		TAfterSaleTicket ticket = resolveTicket(ticketId, cmd == null ? null : cmd.getOrderNo());
		if (ticket.getStatus() != OmsConstants.TICKET_WAIT_ACCEPT
				&& ticket.getStatus() != OmsConstants.TICKET_PROCESSING) {
			throw new BizException(OmsConstants.ERR_TICKET_STATUS_INVALID, "仅待受理/处理中工单可核定：" + ticket.getStatus());
		}
		// BR-23：售后时限校验
		if (ticket.getDeadline() != null && Instant.now().isAfter(ticket.getDeadline())) {
			throw new BizException("AFT_001", "已超过售后处理时限：" + ticket.getDeadline());
		}
		TOrder order = orderRepository.findById(ticket.getOrderId())
			.orElseThrow(() -> new BizException(OmsConstants.ERR_ORDER_NOT_FOUND, "订单不存在：" + ticket.getOrderId()));

		BigDecimal ratio = cmd == null || cmd.getIssueRatio() == null ? ticket.getIssueRatio() : cmd.getIssueRatio();
		List<String> evidence = cmd == null ? null : cmd.getEvidence();

		// BR-25：受理时点信用分快照，会员域不可达则降级为非快赔
		Integer creditScore = snapshotCredit(ticket.getMemberId());
		ticket.setMemberCreditScore(creditScore);

		BigDecimal standard = computeStandard(ticket, baseAmount(ticket, order), ratio);
		BigDecimal received = order.getReceivedAmount() == null ? BigDecimal.ZERO : order.getReceivedAmount();
		if (standard.compareTo(received) > 0) {
			throw new BizException("AFT_003", "核定金额超订单实付：标准=" + standard + "，实付=" + received);
		}

		boolean fastTrack = creditScore != null && creditScore >= FAST_TRACK_CREDIT_MIN
				&& standard.compareTo(FAST_TRACK_STANDARD_MAX) <= 0;
		// AFT_002：非快赔必须有凭证
		if (!fastTrack && isEvidenceEmpty(evidence, ticket)) {
			throw new BizException("AFT_002", "凭证不足，无法核定");
		}

		// BR-12：批次可本地回填（明细行批次），供应商依赖 STK/PUR 域，降级留空
		if (ticket.getOrderItemId() != null) {
			orderItemRepository.findById(ticket.getOrderItemId()).ifPresent(item -> ticket.setBatchId(item.getBatchId()));
		}

		ticket.setIssueRatio(ratio);
		ticket.setApprovedAmount(standard);
		ticket.setFastTrackFlag((byte) (fastTrack ? 1 : 0));
		if (ticket.getStatus() == OmsConstants.TICKET_WAIT_ACCEPT) {
			ticket.setStatus(OmsConstants.TICKET_PROCESSING);
		}
		ticket.setUpdateTime(Instant.now());
		afterSaleTicketRepository.save(ticket);

		AssessResult result = new AssessResult();
		result.setTicketId(ticket.getId());
		result.setTicketNo(ticket.getTicketNo());
		result.setStandardAmount(standard);
		result.setApprovedAmount(standard);
		result.setFastTrack(fastTrack);
		result.setNeedApproval(false);
		result.setResponsibility(ticket.getResponsibility());
		result.setStatus(ticket.getStatus());
		return result;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void closeTicket(Long ticketId, String result, String responsibility) {
		if (StrUtil.isBlank(responsibility)) {
			throw new BizException(OmsConstants.ERR_TICKET_STATUS_INVALID, "定责结论不能为空，未定责工单不可完结");
		}
		TAfterSaleTicket ticket = afterSaleTicketRepository.findById(ticketId)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "售后工单不存在：" + ticketId));
		if (ticket.getStatus() == OmsConstants.TICKET_FINISHED || ticket.getStatus() == OmsConstants.TICKET_CLOSED) {
			throw new BizException(OmsConstants.ERR_TICKET_STATUS_INVALID, "工单已完结/已关闭：" + ticket.getStatus());
		}
		Instant now = Instant.now();
		ticket.setStatus(OmsConstants.TICKET_FINISHED);
		ticket.setVisitResult(result);
		ticket.setResponsibility(responsibility);
		ticket.setUpdateTime(now);
		afterSaleTicketRepository.save(ticket);

		// BR-17：无其他未完结工单则订单 8-售后中 回到 6-已完成
		boolean hasOpenTicket = afterSaleTicketRepository.findByOrderId(ticket.getOrderId()).stream()
			.anyMatch(t -> !t.getId().equals(ticket.getId())
					&& t.getStatus() != OmsConstants.TICKET_FINISHED
					&& t.getStatus() != OmsConstants.TICKET_CLOSED
					&& t.getStatus() != OmsConstants.TICKET_REJECTED);
		if (!hasOpenTicket) {
			orderRepository.findById(ticket.getOrderId()).ifPresent(order -> {
				if (order.getStatus() == OmsConstants.ORDER_AFTER_SALE) {
					byte from = order.getStatus();
					order.setStatus(OmsConstants.ORDER_FINISHED);
					order.setUpdateTime(now);
					orderRepository.save(order);
					appendLog(order, from, OmsConstants.ORDER_FINISHED, "AFTER_SALE_CLOSE", (byte) 1,
							OperatorContext.currentEmpId(), ticket.getTicketNo());
				}
			});
		}
	}

	private TAfterSaleTicket resolveTicket(Long ticketId, String orderNo) {
		if (ticketId != null) {
			return afterSaleTicketRepository.findById(ticketId)
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "售后工单不存在：" + ticketId));
		}
		if (StrUtil.isNotBlank(orderNo)) {
			TOrder order = orderRepository.findByOrderNo(orderNo)
				.orElseThrow(() -> new BizException(OmsConstants.ERR_ORDER_NOT_FOUND, "订单不存在：" + orderNo));
			return afterSaleTicketRepository.findByOrderId(order.getId()).stream()
				.filter(t -> t.getStatus() == OmsConstants.TICKET_WAIT_ACCEPT
						|| t.getStatus() == OmsConstants.TICKET_PROCESSING)
				.findFirst()
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "订单无待核定售后工单：" + orderNo));
		}
		throw new BizException(ErrorCode.COMMON_400, "工单ID与订单号不能同时为空");
	}

	private Integer snapshotCredit(Long memberId) {
		if (memberId == null || memberId == 0L) {
			return null;
		}
		try {
			MemberSnapshotVO snapshot = crmRemoteClient.snapshot(memberId);
			return snapshot == null ? null : snapshot.getCreditScore();
		}
		catch (RuntimeException ex) {
			return null;
		}
	}

	private BigDecimal baseAmount(TAfterSaleTicket ticket, TOrder order) {
		if (ticket.getOrderItemId() != null) {
			return orderItemRepository.findById(ticket.getOrderItemId())
				.map(TOrderItem::getPayAmount)
				.orElse(order.getGoodsAmount());
		}
		return order.getGoodsAmount();
	}

	private BigDecimal computeStandard(TAfterSaleTicket ticket, BigDecimal base, BigDecimal ratio) {
		BigDecimal b = base == null ? BigDecimal.ZERO : base;
		BigDecimal standard;
		if (ratio != null) {
			standard = b.multiply(ratio);
		}
		else if (ticket.getType() == OmsConstants.TICKET_SHORT_WEIGHT) {
			// 缺重退差：无复秤占比时以顾客期望额兜底
			standard = ticket.getExpectAmount() == null ? BigDecimal.ZERO : ticket.getExpectAmount();
		}
		else {
			// 退货/仅退款整单：按基准全额
			standard = b;
		}
		return standard.setScale(2, java.math.RoundingMode.HALF_UP);
	}

	private boolean isEvidenceEmpty(List<String> evidence, TAfterSaleTicket ticket) {
		boolean empty = evidence == null || evidence.isEmpty();
		return empty && StrUtil.isBlank(ticket.getEvidenceJson());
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
