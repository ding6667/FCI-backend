package com.fci.crm.mq;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fci.common.trade.TradeEvent;
import com.fci.crm.constant.CrmConstants;
import com.fci.crm.dto.CouponDtos.CouponRollbackCmd;
import com.fci.crm.dto.CouponDtos.CouponUseCmd;
import com.fci.crm.dto.MemberDtos.PointsChangeCmd;
import com.fci.crm.entity.TradeEventConsume;
import com.fci.crm.mapper.TradeEventConsumeMapper;
import com.fci.crm.service.CouponService;
import com.fci.crm.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * 交易事件消费：按 (eventId + consumer) 抢占幂等键后执行 CRM 副作用，业务与幂等状态同事务提交。
 */
@Service
@RequiredArgsConstructor
public class TradeEventConsumeService {

	/** 消费结果：本次实际执行 / 幂等命中跳过。 */
	public enum ConsumeResult {
		CONSUMED, ALREADY_CONSUMED
	}

	private static final int SUCCESS = 1;

	private static final int PROCESSING = 0;

	private static final int FAILED = 2;

	private final TradeEventConsumeMapper consumeMapper;

	private final CouponService couponService;

	private final MemberService memberService;

	@Transactional(rollbackFor = Exception.class)
	public ConsumeResult consume(TradeEvent event, String consumer, boolean paid) {
		if (event == null) {
			throw new IllegalArgumentException("交易事件为空");
		}
		String eventId = resolveEventId(event, paid);
		TradeEventConsume existing = findByKey(eventId, consumer);
		if (existing != null && Integer.valueOf(SUCCESS).equals(existing.getConsumeStatus())) {
			return ConsumeResult.ALREADY_CONSUMED;
		}
		if (existing == null) {
			TradeEventConsume row = new TradeEventConsume();
			row.setEventId(eventId);
			row.setConsumer(consumer);
			row.setEventType(eventType(paid));
			row.setOrderNo(event.getOrderNo());
			row.setConsumeStatus(PROCESSING);
			row.setRetryCount(0);
			consumeMapper.insert(row);
		}
		else {
			consumeMapper.update(null, Wrappers.<TradeEventConsume>lambdaUpdate()
				.eq(TradeEventConsume::getId, existing.getId())
				.set(TradeEventConsume::getConsumeStatus, PROCESSING)
				.setSql("retry_count = retry_count + 1"));
		}

		if (paid) {
			applyPaid(event);
		}
		else {
			applyCancelled(event);
		}

		consumeMapper.update(null, Wrappers.<TradeEventConsume>lambdaUpdate()
			.eq(TradeEventConsume::getEventId, eventId)
			.eq(TradeEventConsume::getConsumer, consumer)
			.set(TradeEventConsume::getConsumeStatus, SUCCESS)
			.set(TradeEventConsume::getConsumeTime, LocalDateTime.now())
			.set(TradeEventConsume::getErrorMsg, null));
		return ConsumeResult.CONSUMED;
	}

	/**
	 * 失败记账独立事务提交，避免业务回滚丢失重试计数；返回累计重试次数供监听器判定进死信。
	 */
	@Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
	public int recordFailure(TradeEvent event, String consumer, boolean paid, String errorMsg) {
		String eventId = resolveEventId(event, paid);
		String trimmed = errorMsg != null && errorMsg.length() > 500 ? errorMsg.substring(0, 500) : errorMsg;
		TradeEventConsume existing = findByKey(eventId, consumer);
		if (existing == null) {
			TradeEventConsume row = new TradeEventConsume();
			row.setEventId(eventId);
			row.setConsumer(consumer);
			row.setEventType(eventType(paid));
			row.setOrderNo(event == null ? null : event.getOrderNo());
			row.setConsumeStatus(FAILED);
			row.setRetryCount(1);
			row.setErrorMsg(trimmed);
			consumeMapper.insert(row);
			return 1;
		}
		int retry = (existing.getRetryCount() == null ? 0 : existing.getRetryCount()) + 1;
		consumeMapper.update(null, Wrappers.<TradeEventConsume>lambdaUpdate()
			.eq(TradeEventConsume::getId, existing.getId())
			.set(TradeEventConsume::getConsumeStatus, FAILED)
			.set(TradeEventConsume::getRetryCount, retry)
			.set(TradeEventConsume::getErrorMsg, trimmed));
		return retry;
	}

	private void applyPaid(TradeEvent event) {
		if (StringUtils.hasText(event.getMemberCouponCode())) {
			CouponUseCmd useCmd = new CouponUseCmd();
			useCmd.setCouponCode(event.getMemberCouponCode());
			couponService.confirmUse(useCmd);
		}
		Long memberId = event.getMemberId();
		int points = event.getAmount() == null ? 0 : event.getAmount().intValue();
		if (memberId != null && memberId > 0 && points > 0) {
			PointsChangeCmd pointsCmd = new PointsChangeCmd();
			pointsCmd.setPointsChange(points);
			pointsCmd.setChangeType(CrmConstants.POINTS_EARN);
			pointsCmd.setSource("ORDER");
			pointsCmd.setRefNo(event.getOrderNo());
			pointsCmd.setAmountBase(event.getAmount());
			pointsCmd.setRemark("订单支付获积分");
			memberService.changePoints(memberId, pointsCmd);
		}
	}

	private void applyCancelled(TradeEvent event) {
		if (!StringUtils.hasText(event.getMemberCouponCode())) {
			return;
		}
		CouponRollbackCmd rollbackCmd = new CouponRollbackCmd();
		rollbackCmd.setCouponCode(event.getMemberCouponCode());
		rollbackCmd.setFullRefund(Boolean.TRUE);
		rollbackCmd.setReason(event.getReason());
		couponService.rollback(rollbackCmd);
	}

	private TradeEventConsume findByKey(String eventId, String consumer) {
		return consumeMapper.selectOne(Wrappers.<TradeEventConsume>lambdaQuery()
			.eq(TradeEventConsume::getEventId, eventId)
			.eq(TradeEventConsume::getConsumer, consumer)
			.last("LIMIT 1"));
	}

	private String resolveEventId(TradeEvent event, boolean paid) {
		if (event != null && StringUtils.hasText(event.getEventId())) {
			return event.getEventId();
		}
		String orderNo = event == null || !StringUtils.hasText(event.getOrderNo()) ? "UNKNOWN" : event.getOrderNo();
		return orderNo + (paid ? ":PAID" : ":CANCELLED");
	}

	private String eventType(boolean paid) {
		return paid ? "ORDER_PAID" : "ORDER_CANCELLED";
	}

}