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
@Table(name = "t_product", schema = "fci_art")
public class TProduct {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "brand_id", nullable = false)
    private Long brandId;

    @Size(max = 50)
    @NotNull
    @Column(name = "product_code", nullable = false, length = 50)
    private String productCode;

    @Size(max = 200)
    @NotNull
    @Column(name = "product_name", nullable = false, length = 200)
    private String productName;

    @Size(max = 50)
    @Column(name = "pinyin_code", length = 50)
    private String pinyinCode;

    @Size(max = 100)
    @Column(name = "origin", length = 100)
    private String origin;

    @Size(max = 50)
    @Column(name = "storage_condition", length = 50)
    private String storageCondition;

    @Size(max = 10)
    @Column(name = "default_grade", length = 10)
    private String defaultGrade;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "is_fresh", nullable = false)
    private Byte isFresh;

    @Column(name = "shelf_life_days")
    private Integer shelfLifeDays;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "food_cert_flag", nullable = false)
    private Byte foodCertFlag;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Size(max = 255)
    @Column(name = "main_image_url")
    private String mainImageUrl;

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
