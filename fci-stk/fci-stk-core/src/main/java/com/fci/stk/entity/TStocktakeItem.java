package com.fci.stk.entity;

import com.fci.common.entity.AuditEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "t_stocktake_item", schema = "fci_stk")
public class TStocktakeItem extends AuditEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stocktake_id", nullable = false)
    private TStocktake stocktake;

    @NotNull
    @Column(name = "sku_id", nullable = false)
    private Long skuId;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private TBatch batch;

    @Column(name = "shelf_position_id")
    private Long shelfPositionId;

    @NotNull
    @Column(name = "book_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal bookQty;

    @NotNull
    @Column(name = "real_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal realQty;

    @NotNull
    @Column(name = "diff_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal diffQty;

    @Column(name = "unit_cost", precision = 10, scale = 2)
    private BigDecimal unitCost;

    @Column(name = "diff_amount", precision = 10, scale = 2)
    private BigDecimal diffAmount;

    @Size(max = 255)
    @Column(name = "reason")
    private String reason;

    @Column(name = "handle_type")
    private Byte handleType;

}