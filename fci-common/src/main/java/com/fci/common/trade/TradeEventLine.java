package com.fci.common.trade;

import lombok.Data;

import java.io.Serializable;

/** 交易事件中的商品明细行。 */
@Data
public class TradeEventLine implements Serializable {

    private Long skuId;
    private Integer qty;
}