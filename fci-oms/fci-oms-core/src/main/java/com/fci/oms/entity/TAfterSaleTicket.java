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
@Table(name = "t_after_sale_ticket", schema = "fci_oms")
public class TAfterSaleTicket {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Size(max = 32)
    @NotNull
    @Column(name = "ticket_no", nullable = false, length = 32)
    private String ticketNo;

    @NotNull
    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "order_item_id")
    private Long orderItemId;

    @NotNull
    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @NotNull
    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @Column(name = "batch_id")
    private Long batchId;

    @Column(name = "supplier_id")
    private Long supplierId;

    @NotNull
    @Column(name = "type", nullable = false)
    private Byte type;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "source_channel", nullable = false)
    private Byte sourceChannel;

    @Size(max = 255)
    @NotNull
    @Column(name = "apply_reason", nullable = false)
    private String applyReason;

    @Column(name = "issue_ratio", precision = 5, scale = 4)
    private BigDecimal issueRatio;

    @Column(name = "evidence_json")
    private String evidenceJson;

    @Column(name = "expect_amount", precision = 10, scale = 2)
    private BigDecimal expectAmount;

    @Column(name = "approved_amount", precision = 10, scale = 2)
    private BigDecimal approvedAmount;

    @NotNull
    @ColumnDefault("0.00")
    @Column(name = "final_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal finalAmount;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "fast_track_flag", nullable = false)
    private Byte fastTrackFlag;

    @Column(name = "member_credit_score")
    private Integer memberCreditScore;

    @Column(name = "deadline")
    private Instant deadline;

    @Column(name = "handler_emp_id")
    private Long handlerEmpId;

    @Column(name = "approval_id")
    private Long approvalId;

    @Size(max = 255)
    @Column(name = "visit_result")
    private String visitResult;

    @Size(max = 30)
    @Column(name = "responsibility", length = 30)
    private String responsibility;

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
