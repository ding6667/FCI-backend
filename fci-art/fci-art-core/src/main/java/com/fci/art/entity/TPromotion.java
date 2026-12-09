package com.fci.art.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "t_promotion", schema = "fci_art")
public class TPromotion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Size(max = 32)
    @NotNull
    @Column(name = "promo_no", nullable = false, length = 32)
    private String promoNo;

    @Size(max = 100)
    @NotNull
    @Column(name = "promo_name", nullable = false, length = 100)
    private String promoName;

    @NotNull
    @Column(name = "promo_type", nullable = false)
    private Byte promoType;

    @NotNull
    @Column(name = "rule_json", nullable = false)
    private String ruleJson;

    @Size(max = 50)
    @Column(name = "stack_rule", length = 50)
    private String stackRule;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "scope_type", nullable = false)
    private Byte scopeType;

    @Column(name = "scope_json")
    private String scopeJson;

    @NotNull
    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @NotNull
    @Column(name = "end_time", nullable = false)
    private Instant endTime;

    @Column(name = "budget_amount", precision = 10, scale = 2)
    private BigDecimal budgetAmount;

    @NotNull
    @ColumnDefault("0.00")
    @Column(name = "used_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal usedAmount;

    @Column(name = "approval_id")
    private Long approvalId;

    @NotNull
    @ColumnDefault("0")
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
