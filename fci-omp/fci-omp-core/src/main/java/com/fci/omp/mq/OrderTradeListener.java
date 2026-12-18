package com.fci.omp.mq;

import com.fci.common.trade.TradeEvent;
import com.fci.omp.config.RabbitTradeConfig;
import com.fci.omp.service.OrderPaidConsumeService;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 订阅 {@code order.paid}：刷新订单涉及渠道可售。手动 ack，按幂等表去重，失败按次数重试/进死信。
 */
@Component
@RequiredArgsConstructor
public class OrderTradeListener {

    private static final Logger log = LoggerFactory.getLogger(OrderTradeListener.class);

    private final OrderPaidConsumeService consumeService;

    @RabbitListener(queues = RabbitTradeConfig.QUEUE)
    public void onOrderPaid(TradeEvent event, Channel channel,
                            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        OrderPaidConsumeService.Attempt attempt = null;
        try {
            attempt = consumeService.beginAttempt(event);
            if (attempt.alreadyConsumed()) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            consumeService.execute(event);
            consumeService.markSuccess(event.getEventId());
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            int currentAttempt = attempt == null ? 0 : attempt.attempt();
            boolean requeue = currentAttempt < OrderPaidConsumeService.MAX_RETRY;
            log.error("消费 order.paid 失败 eventId={} attempt={} requeue={}",
                    event == null ? null : event.getEventId(), currentAttempt, requeue, e);
            safeMarkFailure(event, e);
            channel.basicNack(deliveryTag, false, requeue);
        }
    }

    private void safeMarkFailure(TradeEvent event, Exception cause) {
        if (event == null || event.getEventId() == null) {
            return;
        }
        try {
            consumeService.markFailure(event.getEventId(), cause.getMessage());
        } catch (Exception markEx) {
            log.error("记录 order.paid 消费失败状态异常 eventId={}", event.getEventId(), markEx);
        }
    }
}