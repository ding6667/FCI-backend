package com.fci.fin.api;

import com.fci.common.api.ApiResult;
import com.fci.fin.dto.BiDtos.BatchWasteUpsertCmd;
import com.fci.fin.dto.BiDtos.DailySalesUpsertCmd;
import com.fci.fin.dto.CostDtos.SkuCostVO;
import com.fci.fin.dto.PaymentDtos.FinRefundCmd;
import com.fci.fin.dto.PaymentDtos.PayCallbackDTO;
import com.fci.fin.dto.PaymentDtos.PayCreateCmd;
import com.fci.fin.dto.PaymentDtos.PaymentVO;
import com.fci.fin.dto.ReconDtos.CreditUsedVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * FIN 对外预留契约（cloud 形态），订单/结算/库存等域按此声明客户端即可调用。
 *
 * <p>本服务不启用 {@code @EnableFeignClients}，该接口仅作为契约声明；服务端实现在
 * {@code InnerFinController}，路径一一对应。内部调用挂载 {@link FinFeignInnerConfig} 携带内部签名。</p>
 *
 * @author 韩德沛 2400580417
 */
@FeignClient(contextId = "remoteFinService", name = "fci-fin",
		url = "${fci.fin.base-url:http://localhost:9102}",
		configuration = FinFeignInnerConfig.class)
public interface RemoteFinService {

	/** 按支付流水号查询支付结果（订单域推进状态前核账）。 */
	@GetMapping("/inner/fin/payments/{payNo}")
	ApiResult<PaymentVO> getPayment(@PathVariable("payNo") String payNo);

	/** 按订单ID查最新支付单（顾客端提交订单后取 payNo）。 */
	@GetMapping("/inner/fin/payments/by-order")
	ApiResult<PaymentVO> getPaymentByOrder(@RequestParam("orderId") Long orderId);

	/** SKU 最新成本（订单域算毛利、定价参考）。 */
	@GetMapping("/inner/fin/sku-costs/latest")
	ApiResult<SkuCostVO> latestCost(@RequestParam("skuId") Long skuId, @RequestParam("storeId") Long storeId);

	/** 渠道挂账额度（渠道同步域限制发货联动，BR-26）。 */
	@GetMapping("/inner/fin/reconciliations/credit-used")
	ApiResult<CreditUsedVO> creditUsed(@RequestParam("channel") String channel);

	/** ETL 推送日销售宽表。 */
	@PostMapping("/inner/fin/reports/daily-sales")
	ApiResult<Void> upsertDailySales(@RequestBody DailySalesUpsertCmd cmd);

	/** ETL 推送批次损耗宽表。 */
	@PostMapping("/inner/fin/reports/batch-waste")
	ApiResult<Void> upsertBatchWaste(@RequestBody BatchWasteUpsertCmd cmd);

	/** 发起支付（OMS 下单同步建支付单；对应 POST /inner/fin/payments）。 */
	@PostMapping("/inner/fin/payments")
	ApiResult<PaymentVO> createPayment(@RequestBody PayCreateCmd cmd);

	/** 支付平台回调（验签+幂等；对应 POST /inner/fin/payments/callback）。 */
	@PostMapping("/inner/fin/payments/callback")
	ApiResult<Boolean> handleCallback(@RequestBody PayCallbackDTO dto);

	/** 原路退款（按支付流水号；对应 POST /inner/fin/refunds）。 */
	@PostMapping("/inner/fin/refunds")
	ApiResult<String> refund(@RequestBody FinRefundCmd cmd);

	/** 日结：按门店+营业日+渠道汇总实收（已退冲减）；对应 GET /inner/fin/payments/received。 */
	@GetMapping("/inner/fin/payments/received")
	ApiResult<java.math.BigDecimal> sumReceived(@RequestParam("storeId") Long storeId,
			@RequestParam("bizDate") java.time.LocalDate bizDate,
			@RequestParam(value = "channel", required = false) Integer channel);

}
