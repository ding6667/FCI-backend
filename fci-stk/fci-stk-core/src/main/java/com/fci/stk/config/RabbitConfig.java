package com.fci.stk.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 交易事件 RabbitMQ 拓扑（C-MQ-TRADE@1）：topic 交换机 {@code fci.trade}、
 * 库存域两个消费队列与死信队列，并声明 JSON 消息转换器。
 * 拓扑以 docs/develop/p0-trade-mq-topology.md 为准。
 */
@Configuration
public class RabbitConfig {

    public static final String EXCHANGE_TRADE = "fci.trade";

    public static final String EXCHANGE_DLX = "fci.trade.dlx";

    public static final String QUEUE_STK_ORDER_PAID = "q.stk.order-paid";

    public static final String QUEUE_STK_ORDER_CANCELLED = "q.stk.order-cancelled";

    public static final String QUEUE_DLQ = "dlq.fci.trade";

    public static final String ROUTING_PAID = "order.paid";

    public static final String ROUTING_CANCELLED = "order.cancelled";

    public static final String ROUTING_DLQ = "dlq.trade";

    @Bean
    public TopicExchange tradeExchange() {
        return new TopicExchange(EXCHANGE_TRADE, true, false);
    }

    @Bean
    public DirectExchange tradeDeadLetterExchange() {
        return new DirectExchange(EXCHANGE_DLX, true, false);
    }

    @Bean
    public Queue stkOrderPaidQueue() {
        return QueueBuilder.durable(QUEUE_STK_ORDER_PAID)
            .deadLetterExchange(EXCHANGE_DLX)
            .deadLetterRoutingKey(ROUTING_DLQ)
            .build();
    }

    @Bean
    public Queue stkOrderCancelledQueue() {
        return QueueBuilder.durable(QUEUE_STK_ORDER_CANCELLED)
            .deadLetterExchange(EXCHANGE_DLX)
            .deadLetterRoutingKey(ROUTING_DLQ)
            .build();
    }

    @Bean
    public Queue tradeDeadLetterQueue() {
        return QueueBuilder.durable(QUEUE_DLQ).build();
    }

    @Bean
    public Binding stkOrderPaidBinding() {
        return BindingBuilder.bind(stkOrderPaidQueue()).to(tradeExchange()).with(ROUTING_PAID);
    }

    @Bean
    public Binding stkOrderCancelledBinding() {
        return BindingBuilder.bind(stkOrderCancelledQueue()).to(tradeExchange()).with(ROUTING_CANCELLED);
    }

    @Bean
    public Binding tradeDeadLetterBinding() {
        return BindingBuilder.bind(tradeDeadLetterQueue()).to(tradeDeadLetterExchange()).with(ROUTING_DLQ);
    }

    @Bean
    public MessageConverter tradeJacksonMessageConverter(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        DefaultJackson2JavaTypeMapper typeMapper = new DefaultJackson2JavaTypeMapper();
        typeMapper.setTrustedPackages("com.fci.common.trade", "java.util", "java.lang");
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }
}