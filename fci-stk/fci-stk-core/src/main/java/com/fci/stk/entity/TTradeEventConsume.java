package com.fci.stk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * 交易事件消费幂等表 t_trade_event_consume（C-MQ-TRADE@1）。
 * (event_id, consumer) 唯一，消费者抢占该行后执行业务副作用。
 */
@Getter
@Setter
@Entity
@Table(name = "t_trade_event_consume")
public class TTradeEventConsume {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "event_id", nullable = false, length = 64)
    private String eventId;

    @Column(name = "consumer", nullable = false, length = 64)
    private String consumer;

    @Column(name = "event_type", nullable = false, length = 32)
    private String eventType;

    @Column(name = "order_no", nullable = false, length = 22)
    private String orderNo;

    @Column(name = "consume_status", nullable = false)
    private Byte consumeStatus;

    @Column(name = "retry_count", nullable = false)
    private Integer retryCount;

    @Column(name = "error_msg", length = 500)
    private String errorMsg;

    @Column(name = "consume_time")
    private LocalDateTime consumeTime;

    @CreationTimestamp
    @Column(name = "create_time", nullable = false, updatable = false)
    private LocalDateTime createTime;

    @UpdateTimestamp
    @Column(name = "update_time", nullable = false)
    private LocalDateTime updateTime;
}