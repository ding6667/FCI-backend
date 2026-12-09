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
@Table(name = "t_compensation", schema = "fci_oms")
public class TCompensation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Size(max = 32)
    @NotNull
    @Column(name = "comp_no", nullable = false, length = 32)
    private String compNo;

    @NotNull
    @Column(name = "ticket_id", nullable = false)
    private Long ticketId;

    @NotNull
    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @NotNull
    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @NotNull
    @Column(name = "comp_type", nullable = false)
    private Byte compType;

    @ColumnDefault("0.00")
    @Column(name = "comp_amount", precision = 10, scale = 2)
    private BigDecimal compAmount;

    @Column(name = "coupon_id")
    private Long couponId;

    @Column(name = "member_coupon_id")
    private Long memberCouponId;

    @ColumnDefault("0")
    @Column(name = "points")
    private Integer points;

    @Size(max = 30)
    @Column(name = "reason_code", length = 30)
    private String reasonCode;

    @Column(name = "standard_amount", precision = 10, scale = 2)
    private BigDecimal standardAmount;

    @Column(name = "diff_from_standard", precision = 10, scale = 2)
    private BigDecimal diffFromStandard;

    @Column(name = "approval_id")
    private Long approvalId;

    @NotNull
    @Column(name = "operator_emp_id", nullable = false)
    private Long operatorEmpId;

    @NotNull
    @Column(name = "occur_time", nullable = false)
    private Instant occurTime;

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
