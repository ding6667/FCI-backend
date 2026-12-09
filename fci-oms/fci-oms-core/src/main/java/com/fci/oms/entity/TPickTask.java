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
@Table(name = "t_pick_task", schema = "fci_oms")
public class TPickTask {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Size(max = 32)
    @NotNull
    @Column(name = "task_no", nullable = false, length = 32)
    private String taskNo;

    @NotNull
    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @NotNull
    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @Column(name = "picker_emp_id")
    private Long pickerEmpId;

    @Column(name = "checker_emp_id")
    private Long checkerEmpId;

    @Size(max = 32)
    @Column(name = "wave_no", length = 32)
    private String waveNo;

    @Size(max = 500)
    @Column(name = "pick_route", length = 500)
    private String pickRoute;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "shortage_flag", nullable = false)
    private Byte shortageFlag;

    @Column(name = "shortage_json")
    private String shortageJson;

    @ColumnDefault("0.00")
    @Column(name = "reweigh_diff_amount", precision = 10, scale = 2)
    private BigDecimal reweighDiffAmount;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "need_customer_confirm", nullable = false)
    private Byte needCustomerConfirm;

    @Column(name = "start_time")
    private Instant startTime;

    @Column(name = "finish_time")
    private Instant finishTime;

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
