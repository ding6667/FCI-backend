package com.fci.oms.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * 缺货等价替换记录（REQ-ORDER-010、BR-11 授权替换）。
 *
 * <p>
 * 一行订单明细最多替换一次（{@code order_item_id} 唯一约束即幂等键）；记录原/替换 SKU、重算金额、
 * 差额与差额结算结果（退款/补收），供顾客授权留痕与售后追溯。
 * </p>
 *
 * @author fci
 */
@Getter
@Setter
@Entity
@Table(name = "oms_order_substitute")
public class TOrderSubstitute {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	private Long id;

	@Size(max = 32)
	@NotNull
	@Column(name = "sub_no", nullable = false, length = 32)
	private String subNo;

	@Size(max = 32)
	@NotNull
	@Column(name = "task_no", nullable = false, length = 32)
	private String taskNo;

	@NotNull
	@Column(name = "order_id", nullable = false)
	private Long orderId;

	@NotNull
	@Column(name = "order_item_id", nullable = false)
	private Long orderItemId;

	@NotNull
	@Column(name = "original_sku_id", nullable = false)
	private Long originalSkuId;

	@NotNull
	@Column(name = "replace_sku_id", nullable = false)
	private Long replaceSkuId;

	@NotNull
	@ColumnDefault("1")
	@Column(name = "weigh_type", nullable = false)
	private Byte weighType;

	@NotNull
	@Column(name = "qty", nullable = false, precision = 10, scale = 3)
	private BigDecimal qty;

	@NotNull
	@ColumnDefault("0.00")
	@Column(name = "original_amount", nullable = false, precision = 10, scale = 2)
	private BigDecimal originalAmount;

	@NotNull
	@Column(name = "replace_unit_price", nullable = false, precision = 10, scale = 2)
	private BigDecimal replaceUnitPrice;

	@NotNull
	@ColumnDefault("0.00")
	@Column(name = "replace_amount", nullable = false, precision = 10, scale = 2)
	private BigDecimal replaceAmount;

	@NotNull
	@ColumnDefault("0.00")
	@Column(name = "diff_amount", nullable = false, precision = 10, scale = 2)
	private BigDecimal diffAmount;

	/** 0-无差额 1-差额退款 2-差额补收。 */
	@NotNull
	@ColumnDefault("0")
	@Column(name = "settle_type", nullable = false)
	private Byte settleType;

	/** 0-待处理 1-成功 2-失败待补偿。 */
	@NotNull
	@ColumnDefault("0")
	@Column(name = "settle_status", nullable = false)
	private Byte settleStatus;

	@Size(max = 64)
	@Column(name = "settle_ref_no", length = 64)
	private String settleRefNo;

	/** 1-顾客线上授权 2-顾客当面授权 3-客服代授权。 */
	@NotNull
	@ColumnDefault("1")
	@Column(name = "authorize_type", nullable = false)
	private Byte authorizeType;

	@Size(max = 64)
	@Column(name = "authorize_ref", length = 64)
	private String authorizeRef;

	@Column(name = "operator_emp_id")
	private Long operatorEmpId;

	@Size(max = 255)
	@Column(name = "remark")
	private String remark;

	@NotNull
	@Column(name = "create_time", nullable = false)
	private Instant createTime;

	@NotNull
	@ColumnDefault("CURRENT_TIMESTAMP")
	@Column(name = "update_time", nullable = false)
	private Instant updateTime;

	@NotNull
	@ColumnDefault("0")
	@Column(name = "is_deleted", nullable = false)
	private Byte isDeleted;

}