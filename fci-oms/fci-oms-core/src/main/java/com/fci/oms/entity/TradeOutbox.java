package com.fci.oms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * 交易事件发件箱（t_trade_outbox）：OMS 本地事务内写入，事务提交后发送 MQ，失败由定时任务补偿重发。
 *
 * @author fci
 */
@Getter
@Setter
@Entity
@Table(name = "t_trade_outbox")
public class TradeOutbox {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	private Long id;

	@Column(name = "event_id", nullable = false, length = 64)
	private String eventId;

	@Column(name = "idempotency_key", nullable = false, length = 128)
	private String idempotencyKey;

	@Column(name = "event_type", nullable = false, length = 32)
	private String eventType;

	@Column(name = "routing_key", nullable = false, length = 64)
	private String routingKey;

	@Column(name = "exchange_name", nullable = false, length = 64)
	private String exchangeName;

	@Column(name = "order_no", nullable = false, length = 22)
	private String orderNo;

	@Column(name = "payload", nullable = false, columnDefinition = "json")
	private String payload;

	/** 0-待发送 1-已发送 2-发送失败待重试 3-已进死信。 */
	@Column(name = "status", nullable = false)
	private Integer status;

	@Column(name = "retry_count", nullable = false)
	private Integer retryCount;

	@Column(name = "next_retry_time")
	private Instant nextRetryTime;

	@Column(name = "last_error", length = 500)
	private String lastError;

	@Column(name = "sent_time")
	private Instant sentTime;

	@Column(name = "create_time", nullable = false)
	private Instant createTime;

	@Column(name = "update_time", nullable = false)
	private Instant updateTime;

	@Column(name = "is_deleted", nullable = false)
	private Integer isDeleted;

}