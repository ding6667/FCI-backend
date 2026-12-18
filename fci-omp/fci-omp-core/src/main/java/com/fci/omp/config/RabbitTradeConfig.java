package com.fci.omp.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fci.common.trade.TradeEventType;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 交易事件 MQ 拓扑：订阅 {@code fci.trade} 的 {@code order.paid}，消费失败经死信进 {@code dlq.fci.trade}。
 *
 * <p>拓扑以 docs/develop/p0-trade-mq-topology.md 与契约 C-MQ-TRADE@1 为准，
 * 队列参数在启动时声明，与 OMS 生产者及 STK/CRM 订阅方一致。</p>
 */
@Configuration
public class RabbitTradeConfig {

    public static final String EXCHANGE = "fci.trade";
    public static final String DLX = "fci.trade.dlx";
    public static final String QUEUE = "q.omp.order-paid";
    public static final String DLQ = "dlq.fci.trade";
    public static final String DLQ_ROUTING_KEY = "dlq.trade";

    @Bean
    public Declarables tradeDeclarables() {
        TopicExchange exchange = new TopicExchange(EXCHANGE, true, false);
        DirectExchange dlx = new DirectExchange(DLX, true, false);
        Queue queue = QueueBuilder.durable(QUEUE)
                .deadLetterExchange(DLX)
                .deadLetterRoutingKey(DLQ_ROUTING_KEY)
                .build();
        Queue dlq = QueueBuilder.durable(DLQ).build();
        Binding binding = BindingBuilder.bind(queue).to(exchange).with(TradeEventType.ORDER_PAID);
        Binding dlqBinding = BindingBuilder.bind(dlq).to(dlx).with(DLQ_ROUTING_KEY);
        return new Declarables(exchange, dlx, queue, dlq, binding, dlqBinding);
    }

    @Bean
    public MessageConverter tradeMessageConverter() {
        ObjectMapper mapper = JsonMapper.builder()
                .addModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .build();
        return new Jackson2JsonMessageConverter(mapper);
    }
}