package com.fci.oms.entity;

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
@Table(name = "t_order_status_log", schema = "fci_oms")
public class TOrderStatusLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Size(max = 22)
    @NotNull
    @Column(name = "order_no", nullable = false, length = 22)
    private String orderNo;

    @Column(name = "from_status")
    private Byte fromStatus;

    @NotNull
    @Column(name = "to_status", nullable = false)
    private Byte toStatus;

    @Size(max = 40)
    @NotNull
    @Column(name = "event", nullable = false, length = 40)
    private String event;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "operator_type", nullable = false)
    private Byte operatorType;

    @Column(name = "operator_id")
    private Long operatorId;

    @Size(max = 255)
    @Column(name = "remark")
    private String remark;

    @NotNull
    @Column(name = "create_time", nullable = false)
    private Instant createTime;

}
