package com.fci.crm.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户行为事件（crm_behavior_event）：按 idempotent_key 幂等，匿名化后可脱敏。
 */
@Data
@TableName("crm_behavior_event")
public class BehaviorEvent implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@TableId(value = "id", type = IdType.AUTO)
	private Long id;

	private String eventType;

	private Long memberId;

	private String memberCode;

	private Long skuId;

	private String skuCode;

	private Long storeId;

	private String storeCode;

	private String channel;

	private String channelCode;

	private BigDecimal amount;

	private LocalDateTime occurTime;

	private Integer consentStatus;

	private Integer anonymized;

	private String rawPayload;

	private String idempotentKey;

	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;

	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;

	@TableLogic
	@TableField(fill = FieldFill.INSERT)
	private Integer isDeleted;

}