package com.fci.omp.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 交易事件消费幂等表，以 {@code (event_id, consumer)} 唯一键去重。
 *
 * <p>共享表 {@code t_trade_event_consume} 见 docs/sql/10_mq_trade.sql，OMP 使用 consumer=omp.order-paid。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "t_trade_event_consume")
public class TradeEventConsume {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false)
    private String eventId;

    @Column(name = "consumer", nullable = false)
    private String consumer;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Column(name = "order_no", nullable = false)
    private String orderNo;

    @Column(name = "consume_status", nullable = false)
    private Integer consumeStatus;

    @Column(name = "retry_count", nullable = false)
    private Integer retryCount;

    @Column(name = "error_msg")
    private String errorMsg;

    @Column(name = "consume_time")
    private LocalDateTime consumeTime;

    @Column(name = "create_time", nullable = false, updatable = false)
    private LocalDateTime createTime;

    @Column(name = "update_time", nullable = false)
    private LocalDateTime updateTime;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createTime == null) {
            createTime = now;
        }
        updateTime = now;
    }

    @PreUpdate
    void onUpdate() {
        updateTime = LocalDateTime.now();
    }
}