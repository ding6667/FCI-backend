package com.fci.stk.dto.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 召回任务视图（INV-007）。
 */
@Data
@Schema(description = "召回任务视图")
public class RecallVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "召回任务ID", example = "1")
	private Long id;

	@Schema(description = "召回任务单号", example = "RL20261221100001")
	private String recallNo;

	@Schema(description = "批次ID", example = "1")
	private Long batchId;

	@Schema(description = "批次号", example = "B20261208-101-S01-001")
	private String batchNo;

	@Schema(description = "SKU ID", example = "101")
	private Long skuId;

	@Schema(description = "门店ID", example = "1")
	private Long storeId;

	@Schema(description = "召回原因", example = "农残抽检不合格")
	private String reason;

	@Schema(description = "状态：0-待处理 1-处理中 2-已完成 3-已关闭", example = "0")
	private Integer status;

	@Schema(description = "受影响订单数", example = "3")
	private Integer affectedOrderCount;

	@Schema(description = "发起人", example = "1")
	private Long operatorEmpId;

	@Schema(description = "备注", example = "监管部门要求")
	private String remark;

	@Schema(description = "创建时间", example = "2026-12-21 10:00:00")
	private LocalDateTime createTime;

	@Schema(description = "更新时间", example = "2026-12-21 10:30:00")
	private LocalDateTime updateTime;

}