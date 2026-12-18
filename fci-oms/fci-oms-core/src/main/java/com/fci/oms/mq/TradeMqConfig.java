package com.fci.oms.mq;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 交易事件 MQ 声明：topic 交换机 {@code fci.trade}（routing key：order.paid / order.cancelled）。
 *
 * @author fci
 */
@Configuration
public class TradeMqConfig {

	public static final String TRADE_EXCHANGE = "fci.trade";

	@Bean
	public TopicExchange tradeExchange() {
		return new TopicExchange(TRADE_EXCHANGE, true, false);
	}

}