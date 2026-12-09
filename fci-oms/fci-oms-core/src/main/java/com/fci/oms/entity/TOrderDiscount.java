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
@Table(name = "t_order_discount", schema = "fci_oms")
public class TOrderDiscount {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "discount_seq", nullable = false)
    private Integer discountSeq;

    @NotNull
    @Column(name = "discount_type", nullable = false)
    private Byte discountType;

    @Size(max = 32)
    @Column(name = "ref_no", length = 32)
    private String refNo;

    @NotNull
    @Column(name = "base_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal baseAmount;

    @NotNull
    @Column(name = "discount_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal discountAmount;

    @NotNull
    @Column(name = "priority", nullable = false)
    private Byte priority;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "stack_flag", nullable = false)
    private Byte stackFlag;

    @Column(name = "rule_snapshot_json")
    private String ruleSnapshotJson;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "rejected_flag", nullable = false)
    private Byte rejectedFlag;

    @Size(max = 255)
    @Column(name = "reject_reason")
    private String rejectReason;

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
