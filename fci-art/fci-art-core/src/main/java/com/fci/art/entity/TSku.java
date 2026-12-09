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
@Table(name = "t_sku", schema = "fci_art")
public class TSku {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Size(max = 50)
    @NotNull
    @Column(name = "sku_code", nullable = false, length = 50)
    private String skuCode;

    @Size(max = 50)
    @Column(name = "barcode", length = 50)
    private String barcode;

    @Column(name = "spec_json")
    private String specJson;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "weigh_type", nullable = false)
    private Byte weighType;

    @Size(max = 10)
    @NotNull
    @ColumnDefault("'500g'")
    @Column(name = "sale_unit", nullable = false, length = 10)
    private String saleUnit;

    @ColumnDefault("0.000")
    @Column(name = "tare_weight", precision = 10, scale = 3)
    private BigDecimal tareWeight;

    @Column(name = "pkg_weight", precision = 10, scale = 3)
    private BigDecimal pkgWeight;

    @Size(max = 10)
    @Column(name = "grade", length = 10)
    private String grade;

    @Column(name = "shelf_life_days")
    private Integer shelfLifeDays;

    @NotNull
    @Column(name = "price", nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @ColumnDefault("0.00")
    @Column(name = "cost_price", precision = 10, scale = 2)
    private BigDecimal costPrice;

    @Column(name = "member_price", precision = 10, scale = 2)
    private BigDecimal memberPrice;

    @NotNull
    @ColumnDefault("0.000")
    @Column(name = "safety_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal safetyQty;

    @ColumnDefault("10")
    @Column(name = "stock_threshold")
    private Integer stockThreshold;

    @Column(name = "min_order_qty", precision = 10, scale = 3)
    private BigDecimal minOrderQty;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "online_flag", nullable = false)
    private Byte onlineFlag;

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
