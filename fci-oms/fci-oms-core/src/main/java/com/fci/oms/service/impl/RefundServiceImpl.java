package com.fci.oms.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.crm.dto.MemberDtos.PointsChangeCmd;
import com.fci.oms.remote.CrmRemoteClient;
import com.fci.oms.constant.OmsConstants;
import com.fci.oms.dto.RefundApplyCmd;
import com.fci.oms.dto.RefundRecordVO;
import com.fci.oms.entity.TAfterSaleTicket;
import com.fci.oms.entity.TOrder;
import com.fci.oms.entity.TOrderItem;
import com.fci.oms.entity.TRefundRecord;
import com.fci.oms.repository.AfterSaleTicketRepository;
import com.fci.oms.repository.OrderItemRepository;
import com.fci.oms.repository.OrderRepository;
import com.fci.oms.repository.RefundRecordRepository;
import com.fci.oms.service.RefundService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 退款流水实现（REQ-ORDER-009、BR-17 退款状态、BR-22 退券、BR-26 退款幂等、BR-31 扣回积分）。
 *
 * <p>
 * 原路退回走 FIN 支付域、转补偿券/退券/扣积分走 CRM 会员域，均 TODO 占位；
 * 本地幂等键、订单支付状态与明细行退量回写已闭环。
 * </p>
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class RefundServiceImpl implements RefundService {

	private final RefundRecordRepository refundRecordRepository;

	private final AfterSaleTicketRepository afterSaleTicketRepository;

	private final OrderRepository orderRepository;

	private final OrderItemRepository orderItemRepository;

	private final CrmRemoteClient crmRemoteClient;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public String apply(RefundApplyCmd cmd) {
		TAfterSaleTicket ticket = afterSaleTicketRepository.findById(cmd.getTicketId())
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "售后工单不存在：" + cmd.getTicketId()));
		if (ticket.getStatus() == OmsConstants.TICKET_REJECTED || ticket.getStatus() == OmsConstants.TICKET_CLOSED) {
			throw new BizException(OmsConstants.ERR_TICKET_STATUS_INVALID, "已驳回/已关闭工单不可发起退款");
		}
		TOrder order = orderRepository.findById(ticket.getOrderId())
			.orElseThrow(() -> new BizException(OmsConstants.ERR_ORDER_NOT_FOUND, "订单不存在：" + ticket.getOrderId()));

		String idempotentKey = SecureUtil.sha256(order.getId() + ":"
				+ (cmd.getLineSeq() == null ? "ALL" : String.valueOf(cmd.getLineSeq()))
				+ ":" + cmd.getTicketId());
		refundRecordRepository.findByIdempotentKey(idempotentKey).ifPresent(existing -> {
			throw new BizException(OmsConstants.ERR_REFUND_DUPLICATE, "重复退款申请，已存在退款单：" + existing.getRefundNo());
		});

		Instant now = Instant.now();
		TRefundRecord record = new TRefundRecord();
		record.setRefundNo(nextRefundNo());
		record.setTicketId(cmd.getTicketId());
		record.setOrderId(order.getId());
		record.setPayId(0L);
		record.setMemberId(order.getMemberId());
		record.setRefundAmount(cmd.getRefundAmount());
		record.setRefundChannel(cmd.getRefundChannel().byteValue());
		record.setIdempotentKey(idempotentKey);
		record.setCouponReturned((byte) 0);
		record.setPointsDeducted(0);
		record.setRefundStatus(OmsConstants.REFUND_INITIATED);
		record.setApplyTime(now);
		record.setCreateTime(now);
		record.setUpdateTime(now);
		record.setIsDeleted((byte) 0);
		refundRecordRepository.save(record);

		// 本地回写：订单支付状态与明细行退量（BR-17）
		BigDecimal totalRefunded = refundRecordRepository.findByOrderId(order.getId()).stream()
			.map(TRefundRecord::getRefundAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
		if (totalRefunded.compareTo(order.getReceivedAmount()) >= 0) {
			order.setPayStatus(OmsConstants.PAY_FULL_REFUND);
		}
		else {
			order.setPayStatus(OmsConstants.PAY_PARTIAL_REFUND);
		}
		order.setUpdateTime(now);
		orderRepository.save(order);

		if (cmd.getLineSeq() != null) {
			orderItemRepository.findByOrderId(order.getId()).stream()
				.filter(i -> i.getLineNo().equals(cmd.getLineSeq()))
				.findFirst()
				.ifPresent(item -> {
					item.setReturnQty(item.getQty());
					item.setReturnAmount(cmd.getRefundAmount());
					item.setSubStatus((byte) 2);
					item.setUpdateTime(now);
					orderItemRepository.save(item);
				});
		}
		// TODO(FIN 支付域)：refund_channel=1 原路退回；TODO(CRM 会员域)：=4 转补偿券、退券（BR-22）、扣回积分（BR-31）
		return record.getRefundNo();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void finish(String refundNo, Byte refundStatus, String platformRefundNo, String failReason) {
		TRefundRecord record = requireRefund(refundNo);
		if (record.getRefundStatus() == OmsConstants.REFUND_SUCCESS) {
			throw new BizException(OmsConstants.ERR_REFUND_DUPLICATE, "退款单已成功，不可重复回写");
		}
		record.setRefundStatus(refundStatus);
		record.setPlatformRefundNo(platformRefundNo);
		record.setFailReason(failReason);
		if (refundStatus == OmsConstants.REFUND_SUCCESS) {
			record.setFinishTime(Instant.now());
			deductPoints(record);
		}
		record.setUpdateTime(Instant.now());
		refundRecordRepository.save(record);
	}

	@Override
	public RefundRecordVO getByRefundNo(String refundNo) {
		return toVO(requireRefund(refundNo));
	}

	@Override
	public List<RefundRecordVO> listByOrder(Long orderId) {
		return refundRecordRepository.findByOrderId(orderId).stream().map(this::toVO).toList();
	}

	private TRefundRecord requireRefund(String refundNo) {
		if (StrUtil.isBlank(refundNo)) {
			throw new BizException(ErrorCode.COMMON_400, "退款单号不能为空");
		}
		return refundRecordRepository.findByRefundNo(refundNo)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "退款单不存在：" + refundNo));
	}


	/**
	 * 退款成功后按订单积分获取比例扣回积分（BR-31），以退款单号为幂等键。
	 */
	private void deductPoints(TRefundRecord record) {
		if (record.getMemberId() == null || record.getMemberId() <= 0 || record.getPointsDeducted() != null
				&& record.getPointsDeducted() > 0) {
			return;
		}
		TOrder order = orderRepository.findById(record.getOrderId()).orElse(null);
		if (order == null || order.getPointsGained() == null || order.getPointsGained() <= 0
				|| order.getReceivableAmount() == null || order.getReceivableAmount().signum() <= 0
				|| record.getRefundAmount() == null) {
			return;
		}
		int points = java.math.BigDecimal.valueOf(order.getPointsGained())
				.multiply(record.getRefundAmount())
				.divide(order.getReceivableAmount(), 0, java.math.RoundingMode.DOWN)
				.intValue();
		if (points <= 0) {
			return;
		}
		PointsChangeCmd cmd = new PointsChangeCmd();
		cmd.setPointsChange(-points);
		cmd.setChangeType(2);
		cmd.setSource("REFUND");
		cmd.setRefNo(record.getRefundNo());
		cmd.setAmountBase(record.getRefundAmount());
		cmd.setRemark("退款成功扣回积分");
		crmRemoteClient.addPoints(record.getMemberId(), cmd);
		record.setPointsDeducted(points);
	}

	private String nextRefundNo() {
		return "RF" + System.currentTimeMillis() + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
	}

	private RefundRecordVO toVO(TRefundRecord record) {
		RefundRecordVO vo = new RefundRecordVO();
		vo.setId(record.getId());
		vo.setRefundNo(record.getRefundNo());
		vo.setTicketId(record.getTicketId());
		vo.setOrderId(record.getOrderId());
		vo.setPayId(record.getPayId());
		vo.setMemberId(record.getMemberId());
		vo.setRefundAmount(record.getRefundAmount());
		vo.setRefundChannel(record.getRefundChannel());
		vo.setIdempotentKey(record.getIdempotentKey());
		vo.setPlatformRefundNo(record.getPlatformRefundNo());
		vo.setCouponReturned(record.getCouponReturned());
		vo.setPointsDeducted(record.getPointsDeducted());
		vo.setRefundStatus(record.getRefundStatus());
		vo.setApplyTime(record.getApplyTime());
		vo.setFinishTime(record.getFinishTime());
		vo.setFailReason(record.getFailReason());
		return vo;
	}

}
