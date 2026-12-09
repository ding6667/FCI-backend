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
@Table(name = "t_refund_record", schema = "fci_oms")
public class TRefundRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Size(max = 32)
    @NotNull
    @Column(name = "refund_no", nullable = false, length = 32)
    private String refundNo;

    @Column(name = "ticket_id")
    private Long ticketId;

    @NotNull
    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @NotNull
    @Column(name = "pay_id", nullable = false)
    private Long payId;

    @NotNull
    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @NotNull
    @Column(name = "refund_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal refundAmount;

    @NotNull
    @Column(name = "refund_channel", nullable = false)
    private Byte refundChannel;

    @Size(max = 64)
    @NotNull
    @Column(name = "idempotent_key", nullable = false, length = 64)
    private String idempotentKey;

    @Size(max = 64)
    @Column(name = "platform_refund_no", length = 64)
    private String platformRefundNo;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "coupon_returned", nullable = false)
    private Byte couponReturned;

    @ColumnDefault("0")
    @Column(name = "points_deducted")
    private Integer pointsDeducted;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "refund_status", nullable = false)
    private Byte refundStatus;

    @NotNull
    @Column(name = "apply_time", nullable = false)
    private Instant applyTime;

    @Column(name = "finish_time")
    private Instant finishTime;

    @Size(max = 255)
    @Column(name = "fail_reason")
    private String failReason;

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
