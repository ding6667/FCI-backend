package com.fci.crm.config;

import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * CRM 交易事件 MQ 拓扑：订阅 q.crm.order-paid / q.crm.order-cancelled，失败经 DLX 进死信队列。
 *
 * <p>拓扑口径见 {@code docs/develop/p0-trade-mq-topology.md}，契约 C-MQ-TRADE@1。</p>
 */
@Configuration
public class CrmRabbitConfig {

	public static final String EXCHANGE = "fci.trade";

	public static final String DLX = "fci.trade.dlx";

	public static final String DLQ = "dlq.fci.trade";

	public static final String DL_ROUTING_KEY = "dlq.trade";

	public static final String QUEUE_ORDER_PAID = "q.crm.order-paid";

	public static final String QUEUE_ORDER_CANCELLED = "q.crm.order-cancelled";

	public static final String CONSUMER_ORDER_PAID = "crm.order-paid";

	public static final String CONSUMER_ORDER_CANCELLED = "crm.order-cancelled";

	@Bean
	public TopicExchange tradeExchange() {
		return new TopicExchange(EXCHANGE, true, false);
	}

	@Bean
	public DirectExchange tradeDeadLetterExchange() {
		return new DirectExchange(DLX, true, false);
	}

	@Bean
	public Queue tradeDeadLetterQueue() {
		return QueueBuilder.durable(DLQ).build();
	}

	@Bean
	public Binding tradeDeadLetterBinding() {
		return BindingBuilder.bind(tradeDeadLetterQueue()).to(tradeDeadLetterExchange()).with(DL_ROUTING_KEY);
	}

	@Bean
	public Queue crmOrderPaidQueue() {
		return businessQueue(QUEUE_ORDER_PAID);
	}

	@Bean
	public Queue crmOrderCancelledQueue() {
		return businessQueue(QUEUE_ORDER_CANCELLED);
	}

	@Bean
	public Binding crmOrderPaidBinding() {
		return BindingBuilder.bind(crmOrderPaidQueue()).to(tradeExchange()).with("order.paid");
	}

	@Bean
	public Binding crmOrderCancelledBinding() {
		return BindingBuilder.bind(crmOrderCancelledQueue()).to(tradeExchange()).with("order.cancelled");
	}

	/**
	 * JSON 转换器，注册 JavaTimeModule 以支持 occurredAt(LocalDateTime) 的 ISO 序列化。
	 */
	@Bean
	public Jackson2JsonMessageConverter rabbitMessageConverter() {
		JsonMapper mapper = JsonMapper.builder()
			.addModule(new JavaTimeModule())
			.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
			.build();
		return new Jackson2JsonMessageConverter(mapper);
	}

	private Queue businessQueue(String name) {
		return QueueBuilder.durable(name)
			.withArgument("x-dead-letter-exchange", DLX)
			.withArgument("x-dead-letter-routing-key", DL_ROUTING_KEY)
			.build();
	}

}