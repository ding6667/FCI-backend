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
@Table(name = "t_delivery_order", schema = "fci_oms")
public class TDeliveryOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Size(max = 32)
    @NotNull
    @Column(name = "delivery_no", nullable = false, length = 32)
    private String deliveryNo;

    @NotNull
    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @NotNull
    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @Column(name = "platform_id")
    private Long platformId;

    @Column(name = "area_id")
    private Long areaId;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "delivery_type", nullable = false)
    private Byte deliveryType;

    @Size(max = 50)
    @Column(name = "rider_name", length = 50)
    private String riderName;

    @Size(max = 20)
    @Column(name = "rider_phone", length = 20)
    private String riderPhone;

    @Column(name = "rider_emp_id")
    private Long riderEmpId;

    @Size(max = 50)
    @Column(name = "package_no", length = 50)
    private String packageNo;

    @Column(name = "distance_km", precision = 5, scale = 2)
    private BigDecimal distanceKm;

    @Column(name = "promise_arrive_time")
    private Instant promiseArriveTime;

    @Column(name = "dispatch_time")
    private Instant dispatchTime;

    @Column(name = "pickup_time")
    private Instant pickupTime;

    @Column(name = "arrive_time")
    private Instant arriveTime;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "sign_status", nullable = false)
    private Byte signStatus;

    @ColumnDefault("0")
    @Column(name = "overtime_minutes")
    private Integer overtimeMinutes;

    @ColumnDefault("0.00")
    @Column(name = "delivery_fee", precision = 10, scale = 2)
    private BigDecimal deliveryFee;

    @Size(max = 255)
    @Column(name = "abnormal_reason")
    private String abnormalReason;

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
