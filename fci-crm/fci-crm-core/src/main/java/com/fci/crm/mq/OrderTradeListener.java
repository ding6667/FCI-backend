package com.fci.crm.mq;

import com.fci.common.trade.TradeEvent;
import com.fci.crm.config.CrmRabbitConfig;
import com.fci.crm.mq.TradeEventConsumeService.ConsumeResult;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 交易事件消费者：order.paid → 核券 + 加积分；order.cancelled → 退券。
 *
 * <p>手动 ack：业务成功 ack；失败累计重试，未达上限重新入队，达上限 reject 进死信队列。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderTradeListener {

	private static final int MAX_RETRY = 3;

	private final TradeEventConsumeService consumeService;

	@RabbitListener(queues = CrmRabbitConfig.QUEUE_ORDER_PAID)
	public void onOrderPaid(TradeEvent event, Channel channel,
			@Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
		handle(event, CrmRabbitConfig.CONSUMER_ORDER_PAID, true, channel, deliveryTag);
	}

	@RabbitListener(queues = CrmRabbitConfig.QUEUE_ORDER_CANCELLED)
	public void onOrderCancelled(TradeEvent event, Channel channel,
			@Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
		handle(event, CrmRabbitConfig.CONSUMER_ORDER_CANCELLED, false, channel, deliveryTag);
	}

	private void handle(TradeEvent event, String consumer, boolean paid, Channel channel, long deliveryTag)
			throws IOException {
		try {
			ConsumeResult result = consumeService.consume(event, consumer, paid);
			if (result == ConsumeResult.ALREADY_CONSUMED) {
				log.info("交易事件已消费，跳过 consumer={} eventId={}", consumer, event.getEventId());
			}
			channel.basicAck(deliveryTag, false);
		}
		catch (Exception ex) {
			log.error("交易事件消费失败 consumer={} eventId={}", consumer,
					event == null ? null : event.getEventId(), ex);
			int retry = consumeService.recordFailure(event, consumer, paid, ex.getMessage());
			if (retry >= MAX_RETRY) {
				log.warn("交易事件重试达上限，转入死信 consumer={} retry={}", consumer, retry);
				channel.basicNack(deliveryTag, false, false);
			}
			else {
				channel.basicNack(deliveryTag, false, true);
			}
		}
	}

}