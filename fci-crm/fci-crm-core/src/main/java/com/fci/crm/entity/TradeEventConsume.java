package com.fci.crm.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 交易事件消费幂等表（t_trade_event_consume），按 (event_id + consumer) 唯一键去重。
 */
@Data
@TableName("t_trade_event_consume")
public class TradeEventConsume implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@TableId(value = "id", type = IdType.AUTO)
	private Long id;

	private String eventId;

	private String consumer;

	private String eventType;

	private String orderNo;

	/** 0-处理中 1-成功 2-失败 */
	private Integer consumeStatus;

	private Integer retryCount;

	private String errorMsg;

	private LocalDateTime consumeTime;

	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;

	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;

}