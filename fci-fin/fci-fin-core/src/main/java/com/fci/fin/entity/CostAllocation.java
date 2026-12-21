package com.fci.fin.entity;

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
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 费用分摊明细（fin_cost_allocation）：券让利/配送补贴/佣金按规则分摊到订单/门店/SKU（REQ-BI-003）。
 *
 * <p>同一批分摊以 {@code total_amount} 保持一致，各行 {@code alloc_amount} 之和等于总额（分位残差归末行）。</p>
 */
@Data
@TableName("fin_cost_allocation")
public class CostAllocation implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@TableId(value = "id", type = IdType.AUTO)
	private Long id;

	private String allocNo;

	private LocalDate bizDate;

	/** 1-券让利 2-配送补贴 3-佣金。 */
	private Integer expenseType;

	private String sourceRef;

	private Long orderId;

	private String orderNo;

	private Long storeId;

	private Long skuId;

	/** 分摊依据：AMOUNT 按金额 / QTY 按数量 / EVEN 均摊。 */
	private String allocBasis;

	private BigDecimal baseAmount;

	private BigDecimal allocRatio;

	private BigDecimal allocAmount;

	private BigDecimal totalAmount;

	private String idempotentKey;

	private Integer metricVersion;

	private Long operatorEmpId;

	private String remark;

	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;

	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;

	@TableLogic
	@TableField(fill = FieldFill.INSERT)
	private Integer isDeleted;

}