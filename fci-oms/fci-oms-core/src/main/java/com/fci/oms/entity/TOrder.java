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
@Table(name = "oms_order")
public class TOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Size(max = 22)
    @NotNull
    @Column(name = "order_no", nullable = false, length = 22)
    private String orderNo;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @NotNull
    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "platform_id", nullable = false)
    private Long platformId;

    @Column(name = "fulfillment_warehouse_id")
    private Long fulfillmentWarehouseId;

    @NotNull
    @Column(name = "channel", nullable = false)
    private Byte channel;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "order_type", nullable = false)
    private Byte orderType;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "status", nullable = false)
    private Byte status;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "pay_status", nullable = false)
    private Byte payStatus;

    @NotNull
    @ColumnDefault("0.00")
    @Column(name = "goods_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal goodsAmount;

    @NotNull
    @ColumnDefault("0.00")
    @Column(name = "discount_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal discountAmount;

    @NotNull
    @ColumnDefault("0.00")
    @Column(name = "freight_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal freightAmount;

    @ColumnDefault("0.00")
    @Column(name = "pack_amount", precision = 10, scale = 2)
    private BigDecimal packAmount;

    @NotNull
    @Column(name = "receivable_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal receivableAmount;

    @ColumnDefault("0.00")
    @Column(name = "received_amount", precision = 10, scale = 2)
    private BigDecimal receivedAmount;

    @Column(name = "member_coupon_id")
    private Long memberCouponId;

    @ColumnDefault("0")
    @Column(name = "points_used")
    private Integer pointsUsed;

    @ColumnDefault("0")
    @Column(name = "points_gained")
    private Integer pointsGained;

    @Column(name = "promise_arrive_time")
    private Instant promiseArriveTime;

    @Column(name = "arrive_time")
    private Instant arriveTime;

    @Column(name = "finish_time")
    private Instant finishTime;

    @Column(name = "expire_pay_time")
    private Instant expirePayTime;

    @Size(max = 255)
    @Column(name = "cancel_reason")
    private String cancelReason;

    @Size(max = 50)
    @Column(name = "receiver_name", length = 50)
    private String receiverName;

    @Size(max = 20)
    @Column(name = "receiver_phone", length = 20)
    private String receiverPhone;

    @Size(max = 255)
    @Column(name = "receiver_address")
    private String receiverAddress;

    @Column(name = "delivery_distance_km", precision = 5, scale = 2)
    private BigDecimal deliveryDistanceKm;

    @Size(max = 10)
    @Column(name = "pickup_code", length = 10)
    private String pickupCode;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "invoice_status", nullable = false)
    private Byte invoiceStatus;

    @Size(max = 255)
    @Column(name = "remark")
    private String remark;

    @Size(max = 64)
    @Column(name = "idempotency_key", length = 64)
    private String idempotencyKey;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "version", nullable = false)
    @Version
    private Integer version;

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
