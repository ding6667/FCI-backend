package com.fci.pur.api;

import com.fci.common.api.ApiResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * 采购域内部服务（供 fci-stk 批次追溯、渠道端资质校验等消费）。
 *
 * <p>
 * url 默认走注册中心负载均衡；直连调试时可配置 {@code fci.purchase.base-url}。
 * </p>
 *
 * @author fci
 */
@FeignClient(contextId = "remotePurchaseService", name = "fci-pur",
		url = "${fci.purchase.base-url:http://localhost:9301}",
		configuration = PurFeignInnerConfig.class)
public interface RemotePurchaseService {

	/**
	 * 查询供应商摘要（BR-12 批次绑定供应商）。
	 */
	@GetMapping("/inner/purchase/supplier/{supplierId}")
	ApiResult<SupplierSummaryVO> getSupplier(@PathVariable("supplierId") Long supplierId);

	/**
	 * 供应商资质校验（BR-09 索证完整性，缺失即阻断入库）。
	 */
	@GetMapping("/inner/purchase/suppliers/{supplierId}/qualification")
	ApiResult<SupplierQualificationVO> checkSupplierQualification(@PathVariable("supplierId") Long supplierId);

	/**
	 * 查询采购单摘要（批次追溯 po_id 反查）。
	 */
	@GetMapping("/inner/purchase/purchase-orders/{poId}")
	ApiResult<PurchaseOrderSummaryVO> getPurchaseOrder(@PathVariable("poId") Long poId);

	/**
	 * 查询验收单摘要（批次追溯 receipt_id 反查）。
	 */
	@GetMapping("/inner/purchase/receipts/{receiptId}")
	ApiResult<ReceiptSummaryVO> getReceipt(@PathVariable("receiptId") Long receiptId);

}