package com.fci.crm.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 会员储值流水（crm_member_balance_record）。流水为事实，账户余额为缓存。
 *
 * <p>该表无 update_time / is_deleted，审计填充按字段存在性跳过。</p>
 */
@Data
@TableName("crm_member_balance_record")
public class MemberBalanceRecord implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@TableId(value = "id", type = IdType.AUTO)
	private Long id;

	private Long memberId;

	private Integer changeType;

	private BigDecimal amount;

	private BigDecimal beforeBalance;

	private BigDecimal afterBalance;

	private String refNo;

	private String remark;

	private Long operatorEmpId;

	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;

}