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
@Table(name = "t_category", schema = "fci_art")
public class TCategory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "parent_id", nullable = false)
    private Long parentId;

    @Size(max = 100)
    @NotNull
    @Column(name = "category_name", nullable = false, length = 100)
    private String categoryName;

    @Size(max = 20)
    @NotNull
    @Column(name = "category_code", nullable = false, length = 20)
    private String categoryCode;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "level_no", nullable = false)
    private Integer levelNo;

    @Size(max = 255)
    @Column(name = "path")
    private String path;

    @NotNull
    @ColumnDefault("3")
    @Column(name = "near_expiry_days", nullable = false)
    private Integer nearExpiryDays;

    @Size(max = 20)
    @Column(name = "storage_type", length = 20)
    private String storageType;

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
