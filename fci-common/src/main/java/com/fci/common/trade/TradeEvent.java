package com.fci.common.trade;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 跨域交易事件消息体，承载 order.paid / order.cancelled 的共享载荷。 */
@Data
public class TradeEvent implements Serializable {

    private String eventId;
    private String orderNo;
    private Long storeId;
    private Long memberId;
    private String memberCouponCode;
    private List<TradeEventLine> lines;
    private String payNo;
    private BigDecimal amount;
    private String reason;
    private LocalDateTime occurredAt;
}