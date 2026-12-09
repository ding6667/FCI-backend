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
@Table(name = "t_shelf_position", schema = "fci_art")
public class TShelfPosition {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @Column(name = "sku_id")
    private Long skuId;

    @Size(max = 30)
    @NotNull
    @Column(name = "position_code", nullable = false, length = 30)
    private String positionCode;

    @Size(max = 20)
    @NotNull
    @Column(name = "area_code", nullable = false, length = 20)
    private String areaCode;

    @Size(max = 20)
    @NotNull
    @Column(name = "shelf_no", nullable = false, length = 20)
    private String shelfNo;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "layer_no", nullable = false)
    private Integer layerNo;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "column_no", nullable = false)
    private Integer columnNo;

    @Size(max = 20)
    @Column(name = "temp_zone", length = 20)
    private String tempZone;

    @Column(name = "capacity", precision = 10, scale = 3)
    private BigDecimal capacity;

    @Column(name = "bind_time")
    private Instant bindTime;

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
