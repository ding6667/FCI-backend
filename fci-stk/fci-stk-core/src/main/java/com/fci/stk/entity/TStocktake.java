package com.fci.stk.entity;

import com.fci.common.entity.AuditEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "t_stocktake", schema = "fci_stk")
public class TStocktake extends AuditEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Size(max = 32)
    @NotNull
    @Column(name = "stocktake_no", nullable = false, length = 32)
    private String stocktakeNo;

    @NotNull
    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "stocktake_type", nullable = false)
    private Byte stocktakeType;

    @Column(name = "scope_json")
    private String scopeJson;

    @NotNull
    @Column(name = "plan_date", nullable = false)
    private LocalDate planDate;

    @Column(name = "start_time")
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @ColumnDefault("0")
    @Column(name = "diff_count")
    private Integer diffCount;

    @ColumnDefault("0.00")
    @Column(name = "diff_amount", precision = 10, scale = 2)
    private BigDecimal diffAmount;

    @NotNull
    @Column(name = "operator_emp_id", nullable = false)
    private Long operatorEmpId;

    @Column(name = "checker_emp_id")
    private Long checkerEmpId;

    @Column(name = "approval_id")
    private Long approvalId;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "status", nullable = false)
    private Byte status;

    @OneToMany(mappedBy = "stocktake", fetch = FetchType.LAZY)
    private List<TStocktakeItem> stocktakeItems = new ArrayList<>();

}