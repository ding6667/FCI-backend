package com.fci.stk.api;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 批次冷链温度区间摘要（顾客端溯源引用）。
 */
public record ColdChainSummaryVO(BigDecimal minTemp, BigDecimal maxTemp, Integer alertCount, Integer recordCount)
		implements Serializable {
}