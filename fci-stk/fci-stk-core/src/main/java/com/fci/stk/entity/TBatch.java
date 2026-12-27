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
@Table(name = "stk_batch")
public class TBatch extends AuditEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Size(max = 18)
    @NotNull
    @Column(name = "batch_no", nullable = false, length = 18)
    private String batchNo;

    @NotNull
    @Column(name = "sku_id", nullable = false)
    private Long skuId;

    @NotNull
    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @Column(name = "shelf_position_id")
    private Long shelfPositionId;

    @Column(name = "receipt_id")
    private Long receiptId;

    @Column(name = "po_id")
    private Long poId;

    @NotNull
    @Column(name = "supplier_id", nullable = false)
    private Long supplierId;

    @Size(max = 10)
    @Column(name = "grade", length = 10)
    private String grade;

    @NotNull
    @Column(name = "in_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal inQty;

    @NotNull
    @Column(name = "available_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal availableQty;

    @NotNull
    @ColumnDefault("0.000")
    @Column(name = "locked_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal lockedQty;

    @NotNull
    @ColumnDefault("0.000")
    @Column(name = "sold_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal soldQty;

    @NotNull
    @ColumnDefault("0.000")
    @Column(name = "waste_qty", nullable = false, precision = 10, scale = 3)
    private BigDecimal wasteQty;

    @Column(name = "production_date")
    private LocalDate productionDate;

    @NotNull
    @Column(name = "expire_date", nullable = false)
    private LocalDate expireDate;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "remaining_days", nullable = false)
    private Integer remainingDays;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "near_expiry_flag", nullable = false)
    private Byte nearExpiryFlag;

    @Column(name = "discount_rate", precision = 5, scale = 4)
    private BigDecimal discountRate;

    /** 检测糖度（°，验收录入，顾客端溯源展示）。 */
    @Column(name = "sugar_degree", precision = 4, scale = 1)
    private BigDecimal sugarDegree;

    /** 农残快检结果（合格/不合格，验收录入）。 */
    @Column(name = "pesticide_result", length = 16)
    private String pesticideResult;

    @Column(name = "cost_price", precision = 10, scale = 2)
    private BigDecimal costPrice;

    @Column(name = "check_time")
    private LocalDateTime checkTime;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "status", nullable = false)
    private Byte status;

    @OneToMany(mappedBy = "batch", fetch = FetchType.LAZY)
    private List<TInventoryLock> inventoryLocks = new ArrayList<>();

    @OneToMany(mappedBy = "batch", fetch = FetchType.LAZY)
    private List<TInventoryLog> inventoryLogs = new ArrayList<>();

    @OneToMany(mappedBy = "batch", fetch = FetchType.LAZY)
    private List<TTransferItem> transferItems = new ArrayList<>();

    @OneToMany(mappedBy = "batch", fetch = FetchType.LAZY)
    private List<TStocktakeItem> stocktakeItems = new ArrayList<>();

    @OneToMany(mappedBy = "batch", fetch = FetchType.LAZY)
    private List<TWasteRecord> wasteRecords = new ArrayList<>();

}