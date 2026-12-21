package com.fci.stk.dto.cmd;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 召回任务创建入参（INV-007）。batchNo 与 batchId 二选一，优先 batchId。
 */
@Data
@Schema(description = "召回任务创建入参")
public class RecallCreateCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "批次ID（优先）", example = "1")
	private Long batchId;

	@Schema(description = "批次号", example = "B20261208-101-S01-001")
	private String batchNo;

	@NotBlank(message = "召回原因不能为空")
	@Schema(description = "召回原因", example = "农残抽检不合格", requiredMode = Schema.RequiredMode.REQUIRED)
	private String reason;

	@Schema(description = "发起人（为空取当前登录人）", example = "1")
	private Long operatorEmpId;

	@Schema(description = "备注", example = "监管部门要求")
	private String remark;

}