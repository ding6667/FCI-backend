package com.fci.stk.entity;

import com.fci.common.entity.AuditEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "t_inventory", schema = "fci_stk")
public class TInventory extends AuditEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Column(name = "sku_id", nullable = false)
    private Long skuId;

    @NotNull
    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @NotNull
    @ColumnDefault("0.000")
    @Column(name = "warehouse_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal warehouseQty;

    @NotNull
    @ColumnDefault("0.000")
    @Column(name = "shelf_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal shelfQty;

    @NotNull
    @ColumnDefault("0.000")
    @Column(name = "frozen_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal frozenQty;

    @NotNull
    @ColumnDefault("0.000")
    @Column(name = "available_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal availableQty;

    @ColumnDefault("0.000")
    @Column(name = "in_transit_qty", precision = 10, scale = 3)
    private BigDecimal inTransitQty;

    @ColumnDefault("0.000")
    @Column(name = "safety_qty", precision = 10, scale = 3)
    private BigDecimal safetyQty;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "warn_flag", nullable = false)
    private Byte warnFlag;

    @Column(name = "last_check_time")
    private LocalDateTime lastCheckTime;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "version", nullable = false)
    private Integer version;

}