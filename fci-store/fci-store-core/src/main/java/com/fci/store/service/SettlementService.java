package com.fci.store.service;

import com.fci.store.dto.vo.DailySettlementVO;
import com.fci.store.dto.cmd.WeighCmd;
import com.fci.store.dto.vo.WeighingVO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * STORE 称重计价、手工改重、日结核对、离线收银准入与收银结算（C-AUTH-DESIGN@1 权威契约）。
 */
public interface SettlementService {

    WeighingVO recordWeighing(WeighCmd cmd);

    BigDecimal manualReweigh(Long weighId, BigDecimal netWeight, Long approvalId);

    DailySettlementVO dailySettle(Long storeId, LocalDate bizDate);

    void handleDiff(Long settlementId, String reason, Long approverEmpId);

    boolean offlineSettleAllowed(Long storeId);

    /** 收银结算：会员识别、等级优惠计算、发起支付。 */
    Map<String, Object> checkout(Map<String, Object> body);

    /** 组合支付：按支付明细逐笔发起渠道支付。 */
    Map<String, Object> checkoutCombined(Map<String, Object> body);

    /** 支付回调：先落 FIN 支付结果，再推进订单已支付。 */
    boolean handlePaymentCallback(Map<String, Object> body);
}