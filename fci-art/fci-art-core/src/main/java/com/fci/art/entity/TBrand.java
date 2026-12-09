package com.fci.art.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "t_brand", schema = "fci_art")
public class TBrand {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Size(max = 100)
    @NotNull
    @Column(name = "brand_name", nullable = false, length = 100)
    private String brandName;

    @Size(max = 255)
    @Column(name = "logo_url")
    private String logoUrl;

    @Column(name = "supplier_id")
    private Long supplierId;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "is_own", nullable = false)
    private Byte isOwn;

    @ColumnDefault("0")
    @Column(name = "sort_order")
    private Integer sortOrder;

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
