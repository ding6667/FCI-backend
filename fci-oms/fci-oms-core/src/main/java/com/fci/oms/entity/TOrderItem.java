package com.fci.oms.entity;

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
@Table(name = "t_order_item", schema = "fci_oms")
public class TOrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "line_no", nullable = false)
    private Integer lineNo;

    @NotNull
    @Column(name = "sku_id", nullable = false)
    private Long skuId;

    @Column(name = "batch_id")
    private Long batchId;

    @Size(max = 200)
    @NotNull
    @Column(name = "product_name_snap", nullable = false, length = 200)
    private String productNameSnap;

    @Size(max = 50)
    @NotNull
    @Column(name = "sku_code_snap", nullable = false, length = 50)
    private String skuCodeSnap;

    @Column(name = "spec_json_snap")
    private String specJsonSnap;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "weigh_type", nullable = false)
    private Byte weighType;

    @NotNull
    @Column(name = "qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal qty;

    @Column(name = "est_net_weight", precision = 10, scale = 3)
    private BigDecimal estNetWeight;

    @Column(name = "net_weight", precision = 10, scale = 3)
    private BigDecimal netWeight;

    @Column(name = "tare_weight", precision = 10, scale = 3)
    private BigDecimal tareWeight;

    @NotNull
    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "origin_price", precision = 10, scale = 2)
    private BigDecimal originPrice;

    @Column(name = "discount_type")
    private Byte discountType;

    @NotNull
    @ColumnDefault("0.00")
    @Column(name = "discount_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal discountAmount;

    @NotNull
    @Column(name = "pay_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal payAmount;

    @Column(name = "cost_amount", precision = 10, scale = 2)
    private BigDecimal costAmount;

    @ColumnDefault("0.000")
    @Column(name = "return_qty", precision = 10, scale = 3)
    private BigDecimal returnQty;

    @ColumnDefault("0.00")
    @Column(name = "return_amount", precision = 10, scale = 2)
    private BigDecimal returnAmount;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "sub_status", nullable = false)
    private Byte subStatus;

    @Column(name = "replace_sku_id")
    private Long replaceSkuId;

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
