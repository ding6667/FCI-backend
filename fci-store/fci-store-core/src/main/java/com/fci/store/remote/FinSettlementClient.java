package com.fci.store.remote;

import com.fci.common.api.ApiResult;
import com.fci.fin.api.FinFeignInnerConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 门店日结取 FIN 分渠道实收的消费侧客户端。
 *
 * <p>按支付渠道（{@code CHANNEL_CASH/WECHAT/ALIPAY/UNIONPAY/PLATFORM/BALANCE/OFFLINE_POS}）聚合当日
 * 已扣退款的实收金额。FIN 侧应提供对应的内部端点 {@code GET /inner/fin/payments/received}；
 * 端点不可达时由调用方 try-catch 降级（该渠道计 0）。</p>
 */
@FeignClient(contextId = "finSettlementClient", name = "fci-fin",
        url = "${fci.fin.base-url:http://localhost:9102}",
        configuration = FinFeignInnerConfig.class)
public interface FinSettlementClient {

    /**
     * 汇总某门店某营业日、某支付渠道的实收（已退款冲减）。
     *
     * @param storeId 门店ID
     * @param bizDate 营业日期
     * @param channel 支付渠道编码，空表示全部
     */
    @GetMapping("/inner/fin/payments/received")
    ApiResult<BigDecimal> sumReceived(@RequestParam("storeId") Long storeId,
                                      @RequestParam("bizDate") LocalDate bizDate,
                                      @RequestParam(value = "channel", required = false) Integer channel);

}