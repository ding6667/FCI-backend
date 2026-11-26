package com.fci.employee.entity;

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
 * 敏感操作审批留痕（t_approval_record）。
 *
 * <p>
 * approveResult：0-待审 1-通过 2-驳回 3-撤回；needLevel=1 为额度内自动通过，2 为需上级裁决。
 * snapshotJson 落库为 MySQL JSON 列，实体以原文 String 承载。
 * </p>
 */
@Data
@TableName("t_approval_record")
public class ApprovalRecord implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@TableId(value = "id", type = IdType.AUTO)
	private Long id;

	private String approvalNo;

	private String bizType;

	private Long bizId;

	private String bizNo;

	private Long applyEmpId;

	private BigDecimal applyAmount;

	private Integer needLevel;

	private Long approverEmpId;

	private Integer approveResult;

	private LocalDateTime approveTime;

	private String approveRemark;

	private String snapshotJson;

	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;

	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;

	@TableLogic
	@TableField(fill = FieldFill.INSERT)
	private Integer isDeleted;

}