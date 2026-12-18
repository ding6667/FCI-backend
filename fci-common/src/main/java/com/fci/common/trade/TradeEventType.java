package com.fci.common.trade;

/** 交易事件类型常量，同时作为 RabbitMQ routing key。 */
public final class TradeEventType {

    public static final String ORDER_PAID = "order.paid";
    public static final String ORDER_CANCELLED = "order.cancelled";

    private TradeEventType() {
    }
}