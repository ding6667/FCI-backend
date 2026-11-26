package com.fci.employee.entity;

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
 * 操作审计日志（t_operation_log）。
 *
 * <p>
 * 流水表：只有 create_time，没有 update_time / is_deleted，实体不得补这两个字段。
 * </p>
 */
@Data
@TableName("t_operation_log")
public class OperationLog implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@TableId(value = "id", type = IdType.AUTO)
	private Long id;

	private Long operatorEmpId;

	private Integer operatorType;

	private String module;

	private String action;

	private String targetType;

	private Long targetId;

	private String beforeJson;

	private String afterJson;

	private String clientIp;

	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;

}