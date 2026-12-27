package com.fci.fin.controller;

import com.fci.common.api.ApiResult;
import com.fci.fin.dto.BiDtos.BatchWasteUpsertCmd;
import com.fci.fin.dto.BiDtos.DailySalesUpsertCmd;
import com.fci.fin.dto.CostDtos.SkuCostVO;
import com.fci.fin.dto.PaymentDtos.FinRefundCmd;
import com.fci.fin.dto.PaymentDtos.PayCallbackCmd;
import com.fci.fin.dto.PaymentDtos.PayCallbackDTO;
import com.fci.fin.dto.PaymentDtos.PayCreateCmd;
import com.fci.fin.dto.PaymentDtos.PayCreateVO;
import com.fci.fin.dto.PaymentDtos.PaymentVO;
import com.fci.fin.dto.PaymentDtos.RefundCmd;
import com.fci.fin.dto.ReconDtos.CreditUsedVO;
import com.fci.fin.service.BiService;
import com.fci.fin.service.PaymentService;
import com.fci.fin.service.ReconciliationService;
import com.fci.fin.service.SkuCostService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * FIN 内部接口，仅服务间调用；由 fci-security 的 InnerAuthFilter 校验签名与 nonce。
 *
 * <p>对外契约见 {@code com.fci.fin.api.RemoteFinService}。</p>
 */
@RestController
@RequestMapping("/inner/fin")
@RequiredArgsConstructor
@Tag(name = "内部接口-FIN")
public class InnerFinController {

	private final PaymentService paymentService;

	private final SkuCostService skuCostService;

	private final ReconciliationService reconciliationService;

	private final BiService biService;

	@GetMapping("/payments/{payNo}")
	@Operation(summary = "按支付流水号查询（订单域核账）")
	public ApiResult<PaymentVO> payment(
			@Parameter(description = "支付流水号", example = "P20261201001") @PathVariable String payNo) {
		return ApiResult.ok(paymentService.getByPayNo(payNo));
	}

	@GetMapping("/payments/by-order")
	@Operation(summary = "I12 按订单ID查最新支付单（顾客端提交订单后取 payNo）")
	public ApiResult<PaymentVO> paymentByOrder(
			@Parameter(description = "订单ID", example = "1") @RequestParam("orderId") Long orderId) {
		java.util.List<PaymentVO> list = paymentService.getByOrder(orderId);
		if (list == null || list.isEmpty()) {
			return ApiResult.ok(null);
		}
		PaymentVO latest = list.get(0);
		for (PaymentVO vo : list) {
			if (vo.getId() != null && (latest.getId() == null || vo.getId() > latest.getId())) {
				latest = vo;
			}
		}
		return ApiResult.ok(latest);
	}

	@GetMapping("/payments/received")
	@Operation(summary = "日结：按门店+营业日+渠道汇总实收")
	public ApiResult<java.math.BigDecimal> sumReceived(
			@RequestParam("storeId") Long storeId,
			@RequestParam("bizDate") @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate bizDate,
			@RequestParam(value = "channel", required = false) Integer channel) {
		com.fci.fin.dto.PaymentDtos.SumQuery q = new com.fci.fin.dto.PaymentDtos.SumQuery();
		q.setStoreId(storeId);
		q.setBizDate(bizDate);
		q.setChannel(channel);
		return ApiResult.ok(paymentService.sumReceived(q));
	}

	@PostMapping("/payments")
	@Operation(summary = "发起支付（OMS 下单同步建支付单）")
	public ApiResult<PaymentVO> createPayment(@Valid @RequestBody PayCreateCmd cmd) {
		PayCreateVO created = paymentService.createPayment(cmd);
		return ApiResult.ok(paymentService.getByPayNo(created.getPayNo()));
	}

	@PostMapping("/payments/callback")
	@Operation(summary = "支付平台回调（验签+幂等）")
	public ApiResult<Boolean> handleCallback(@RequestBody PayCallbackDTO dto) {
		return ApiResult.ok(paymentService.handleCallback(toCallbackCmd(dto)));
	}

	@PostMapping("/refunds")
	@Operation(summary = "原路退款（按支付流水号，幂等键兜底）")
	public ApiResult<String> refund(@Valid @RequestBody FinRefundCmd cmd) {
		PaymentVO payment = paymentService.getByPayNo(cmd.getPayNo());
		RefundCmd refundCmd = new RefundCmd();
		refundCmd.setPayId(payment.getId());
		refundCmd.setAmount(cmd.getAmount());
		refundCmd.setIdempotentKey(cmd.getIdempotentKey());
		return ApiResult.ok(paymentService.refund(refundCmd));
	}

	@GetMapping("/sku-costs/latest")
	@Operation(summary = "SKU 最新成本（订单域毛利/定价）")
	public ApiResult<SkuCostVO> latestCost(
			@Parameter(description = "SKU ID", example = "1")
			@RequestParam(required = false, defaultValue = "1") Long skuId,
			@Parameter(description = "门店ID，0 为全店口径", example = "0")
			@RequestParam(required = false, defaultValue = "0") Long storeId) {
		return ApiResult.ok(skuCostService.latestCost(skuId, storeId));
	}

	@GetMapping("/reconciliations/credit-used")
	@Operation(summary = "渠道挂账额度（风控联动）")
	public ApiResult<CreditUsedVO> creditUsed(
			@Parameter(description = "渠道", example = "WECHAT")
			@RequestParam(required = false, defaultValue = "WECHAT") String channel) {
		return ApiResult.ok(reconciliationService.creditLimitUsed(channel));
	}

	@PostMapping("/reports/daily-sales")
	@Operation(summary = "ETL 推送日销售宽表（幂等 upsert）")
	public ApiResult<Void> upsertDailySales(@RequestBody DailySalesUpsertCmd cmd) {
		biService.upsertDailySales(cmd);
		return ApiResult.ok();
	}

	@PostMapping("/reports/batch-waste")
	@Operation(summary = "ETL 推送批次损耗宽表（幂等 upsert）")
	public ApiResult<Void> upsertBatchWaste(@Valid @RequestBody BatchWasteUpsertCmd cmd) {
		biService.upsertBatchWaste(cmd);
		return ApiResult.ok();
	}

	private PayCallbackCmd toCallbackCmd(PayCallbackDTO dto) {
		PayCallbackCmd cmd = new PayCallbackCmd();
		cmd.setChannel(dto.getChannel());
		cmd.setPlatformTradeNo(dto.getPlatformTradeNo());
		cmd.setOutTradeNo(dto.getOutTradeNo());
		cmd.setAmount(dto.getAmount());
		cmd.setTradeStatus(dto.getTradeStatus());
		cmd.setPaidTime(dto.getPaidTime());
		cmd.setFeeAmount(dto.getFeeAmount());
		cmd.setSign(dto.getSign());
		cmd.setRawBody(dto.getRawBody());
		return cmd;
	}

}
