package com.fci.stk.mq;

import com.fci.common.trade.TradeEvent;
import com.fci.common.trade.TradeEventType;
import com.fci.stk.config.RabbitConfig;
import com.fci.stk.entity.TInventoryLock;
import com.fci.stk.entity.TTradeEventConsume;
import com.fci.stk.repository.InventoryLockRepository;
import com.fci.stk.service.contract.StockContractService;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

/**
 * 订阅交易事件（C-MQ-TRADE@1）：order.paid → 扣减库存；order.cancelled → 整单释放。
 * 消费按 (event_id, consumer) 幂等；失败重试 3 次后转死信，不阻塞主流程。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderTradeListener {

    private static final String CONSUMER_PAID = "stk.order-paid";

    private static final String CONSUMER_CANCELLED = "stk.order-cancelled";

    private static final int MAX_RETRY = 3;

    private static final byte LOCK_STATUS_LOCKING = 0;

    private final StockContractService stockContractService;

    private final TradeEventConsumeService consumeService;

    private final InventoryLockRepository lockRepository;

    @RabbitListener(queues = RabbitConfig.QUEUE_STK_ORDER_PAID)
    public void onOrderPaid(TradeEvent event, Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        handle(event, TradeEventType.ORDER_PAID, CONSUMER_PAID, channel, deliveryTag, () -> deduct(event));
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_STK_ORDER_CANCELLED)
    public void onOrderCancelled(TradeEvent event, Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        handle(event, TradeEventType.ORDER_CANCELLED, CONSUMER_CANCELLED, channel, deliveryTag, () -> release(event));
    }

    private void deduct(TradeEvent event) {
        Long orderId = resolveOrderId(event.getOrderNo());
        if (orderId == null || lockRepository.findByOrderIdAndStatus(orderId, LOCK_STATUS_LOCKING).isEmpty()) {
            // 无锁定中的记录说明已扣减或从未锁定，重复消费安全跳过
            log.warn("order.paid 无可扣减锁定记录，跳过 eventId={} orderNo={}", event.getEventId(), event.getOrderNo());
            return;
        }
        stockContractService.deductInventory(orderId, event.getOrderNo());
    }

    private void release(TradeEvent event) {
        Long orderId = resolveOrderId(event.getOrderNo());
        if (orderId == null) {
            log.warn("order.cancelled 无可释放锁定记录，跳过 eventId={} orderNo={}", event.getEventId(),
                    event.getOrderNo());
            return;
        }
        String reason = event.getReason() == null || event.getReason().isBlank() ? "订单取消" : event.getReason();
        stockContractService.releaseByOrder(orderId, reason);
    }

    private void handle(TradeEvent event, String eventType, String consumer, Channel channel, long deliveryTag,
            Runnable action) throws IOException {
        TTradeEventConsume record = consumeService.beginConsume(event, consumer, eventType);
        if (record == null) {
            channel.basicAck(deliveryTag, false);
            return;
        }
        try {
            action.run();
            consumeService.markSuccess(record);
            channel.basicAck(deliveryTag, false);
        }
        catch (Exception ex) {
            int retries = consumeService.markFailure(record, ex.getMessage());
            if (retries < MAX_RETRY) {
                channel.basicNack(deliveryTag, false, true);
            }
            else {
                log.error("交易事件消费重试耗尽转死信 consumer={} eventId={}", consumer, event.getEventId(), ex);
                channel.basicNack(deliveryTag, false, false);
            }
        }
    }

    private Long resolveOrderId(String orderNo) {
        List<TInventoryLock> locks = lockRepository.findByOrderNo(orderNo);
        return locks.stream().map(TInventoryLock::getOrderId).findFirst().orElse(null);
    }
}