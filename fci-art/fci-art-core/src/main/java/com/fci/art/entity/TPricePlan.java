package com.fci.art.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "t_price_plan", schema = "fci_art")
public class TPricePlan {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Column(name = "sku_id", nullable = false)
    private Long skuId;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @Column(name = "batch_id")
    private Long batchId;

    @Column(name = "promo_id")
    private Long promoId;

    @NotNull
    @Column(name = "price_type", nullable = false)
    private Byte priceType;

    @NotNull
    @Column(name = "price", nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "discount_rate", precision = 5, scale = 4)
    private BigDecimal discountRate;

    @NotNull
    @Column(name = "effect_start", nullable = false)
    private Instant effectStart;

    @NotNull
    @Column(name = "effect_end", nullable = false)
    private Instant effectEnd;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "stackable", nullable = false)
    private Byte stackable;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "priority", nullable = false)
    private Integer priority;

    @Column(name = "approval_id")
    private Long approvalId;

    @NotNull
    @Column(name = "operator_emp_id", nullable = false)
    private Long operatorEmpId;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "status", nullable = false)
    private Byte status;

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
