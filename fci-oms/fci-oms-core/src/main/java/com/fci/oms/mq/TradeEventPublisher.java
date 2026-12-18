package com.fci.oms.mq;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.common.trade.TradeEvent;
import com.fci.oms.entity.TradeOutbox;
import com.fci.oms.repository.TradeOutboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * 交易事件发件箱发布器：本地事务写 t_trade_outbox，事务提交后发送 {@code fci.trade}，
 * 发送失败落 status=2 由定时任务指数退避补偿重发。
 *
 * @author fci
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TradeEventPublisher {

	private static final int STATUS_PENDING = 0;

	private static final int STATUS_SENT = 1;

	private static final int STATUS_FAILED = 2;

	private static final int STATUS_DEAD = 3;

	private static final int MAX_RETRY = 5;

	private final TradeOutboxRepository tradeOutboxRepository;

	private final ObjectMapper objectMapper;

	private final ObjectProvider<RabbitTemplate> rabbitTemplateProvider;

	/**
	 * 写入发件箱（与调用方本地事务同提交），提交后异步发送。事件已入箱则幂等跳过。
	 */
	@Transactional(rollbackFor = Exception.class)
	public void publish(TradeEvent event, String eventType, String routingKey) {
		if (event == null || event.getEventId() == null || event.getEventId().isBlank()) {
			throw new BizException(ErrorCode.COMMON_400, "交易事件缺少 eventId");
		}
		if (tradeOutboxRepository.existsByEventId(event.getEventId())) {
			log.debug("交易事件已入箱，跳过 eventId={}", event.getEventId());
			return;
		}
		Instant now = Instant.now();
		TradeOutbox box = new TradeOutbox();
		box.setEventId(event.getEventId());
		box.setIdempotencyKey(event.getEventId());
		box.setEventType(eventType);
		box.setRoutingKey(routingKey);
		box.setExchangeName(TradeMqConfig.TRADE_EXCHANGE);
		box.setOrderNo(event.getOrderNo());
		box.setPayload(toJson(event));
		box.setStatus(STATUS_PENDING);
		box.setRetryCount(0);
		box.setNextRetryTime(now);
		box.setCreateTime(now);
		box.setUpdateTime(now);
		box.setIsDeleted(0);
		tradeOutboxRepository.save(box);

		Long outboxId = box.getId();
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					trySend(outboxId);
				}
			});
		}
		else {
			trySend(outboxId);
		}
	}

	/**
	 * 补偿重发：扫描待发送（进程中断遗留）与失败待重试且到期的发件箱记录。
	 */
	@Scheduled(fixedDelay = 30_000, initialDelay = 15_000)
	public void relayPending() {
		List<TradeOutbox> pending = new ArrayList<>();
		pending.addAll(tradeOutboxRepository.findTop100ByStatusOrderByIdAsc(STATUS_PENDING));
		pending.addAll(tradeOutboxRepository
			.findTop100ByStatusAndNextRetryTimeBeforeOrderByIdAsc(STATUS_FAILED, Instant.now()));
		for (TradeOutbox box : pending) {
			trySend(box.getId());
		}
		if (!pending.isEmpty()) {
			log.info("交易事件补偿扫描 {} 条", pending.size());
		}
	}

	private void trySend(Long outboxId) {
		TradeOutbox box = tradeOutboxRepository.findById(outboxId).orElse(null);
		if (box == null || Integer.valueOf(STATUS_SENT).equals(box.getStatus())) {
			return;
		}
		RabbitTemplate rabbitTemplate = rabbitTemplateProvider.getIfAvailable();
		if (rabbitTemplate == null) {
			markFailed(box, "RabbitTemplate 不可用");
			return;
		}
		try {
			MessageProperties props = new MessageProperties();
			props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
			props.setContentEncoding(StandardCharsets.UTF_8.name());
			Message message = new Message(box.getPayload().getBytes(StandardCharsets.UTF_8), props);
			rabbitTemplate.send(box.getExchangeName(), box.getRoutingKey(), message);
			Instant now = Instant.now();
			box.setStatus(STATUS_SENT);
			box.setSentTime(now);
			box.setUpdateTime(now);
			box.setLastError(null);
			tradeOutboxRepository.save(box);
			log.info("交易事件发送成功 eventId={}", box.getEventId());
		}
		catch (RuntimeException ex) {
			markFailed(box, ex.getMessage());
		}
	}

	private void markFailed(TradeOutbox box, String error) {
		int retry = box.getRetryCount() == null ? 0 : box.getRetryCount() + 1;
		Instant now = Instant.now();
		box.setRetryCount(retry);
		box.setLastError(truncate(error));
		box.setUpdateTime(now);
		if (retry >= MAX_RETRY) {
			box.setStatus(STATUS_DEAD);
			log.error("交易事件发送重试耗尽转死信 eventId={}, error={}", box.getEventId(), error);
		}
		else {
			box.setStatus(STATUS_FAILED);
			long backoffSeconds = Math.min(60L, 1L << retry);
			box.setNextRetryTime(now.plus(Duration.ofSeconds(backoffSeconds)));
			log.warn("交易事件发送失败待重试 eventId={}, retry={}, error={}", box.getEventId(), retry, error);
		}
		tradeOutboxRepository.save(box);
	}

	private String toJson(TradeEvent event) {
		try {
			return objectMapper.writeValueAsString(event);
		}
		catch (JsonProcessingException e) {
			throw new BizException(ErrorCode.COMMON_500, "交易事件序列化失败：" + e.getMessage());
		}
	}

	private String truncate(String error) {
		if (error == null) {
			return null;
		}
		return error.length() > 500 ? error.substring(0, 500) : error;
	}

}