package com.fci.oms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 配送派单入参。
 *
 * @author fci
 */
@Data
@Schema(description = "配送派单入参")
public class DeliveryDispatchCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "自营骑手员工ID")
	private Long riderEmpId;

	@Schema(description = "骑手姓名")
	private String riderName;

	@Schema(description = "骑手电话（脱敏）")
	private String riderPhone;

	@Schema(description = "包裹号（DF-20）")
	private String packageNo;

}
