package com.fci.stk.api;

import com.fci.common.api.ApiResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 库存域内部服务（供 fci-pur 验收入库、订单域锁定库存等消费）。
 *
 * <p>
 * url 默认走注册中心负载均衡；直连调试时可配置 {@code fci.stk.base-url}。
 * </p>
 *
 * @author fci
 */
@FeignClient(contextId = "remoteStkBatchService", name = "fci-stk",
		url = "${fci.stk.base-url:http://localhost:9200}",
		configuration = StkFeignInnerConfig.class)
public interface RemoteStkBatchService {

	/**
	 * 验收合格行生成批次（BR-12，批次号由库存域生成）。
	 */
	@PostMapping("/inner/stk/batch/create")
	ApiResult<BatchSummaryVO> createBatch(@RequestBody BatchCreateCmd cmd);

	/**
	 * 批次入库并写库存流水（stk_inventory_log type=1 采购入库）。
	 */
	@PostMapping("/inner/stk/batch/stock-in")
	ApiResult<Void> stockIn(@RequestBody StockAdjustCmd cmd);

	/**
	 * 按 SKU×门店查询库存汇总（补货建议 REQ-SCM-001 引用）。
	 */
	@GetMapping("/inner/stk/inventory")
	ApiResult<java.util.Map<String, Object>> getInventory(@RequestParam("skuId") Long skuId,
			@RequestParam("storeId") Long storeId);

	/**
	 * 按门店查询全部 SKU 库存（补货建议 REQ-SCM-001 引用）。
	 */
	@GetMapping("/inner/stk/inventory/by-store")
	ApiResult<java.util.List<InventoryItem>> listByStore(@RequestParam("storeId") Long storeId);

	/**
	 * 补货建议因子（在库可用/安全库存/近效期可售量/近7日销量），按门店聚合，供 fci-pur 计算补货建议。
	 */
	@GetMapping("/inner/stk/replenish-factors")
	ApiResult<java.util.List<ReplenishFactor>> replenishFactors(@RequestParam("storeId") Long storeId);

	/**
	 * I9 该 SKU×门店 剩余效期最近的可用批次（无可用批次 data=null）。
	 */
	@GetMapping("/inner/stk/batches/nearest")
	ApiResult<NearestBatchVO> nearestBatch(@RequestParam("skuId") Long skuId, @RequestParam("storeId") Long storeId);

	/**
	 * I10 批次冷链温度区间摘要。
	 */
	@GetMapping("/inner/stk/cold-chain/summary")
	ApiResult<ColdChainSummaryVO> coldChainSummary(@RequestParam("batchId") Long batchId);

	/**
	 * I17 批次溯源护照（批次信息 + 4 段时间线 + 4 格检测，供 AI 问果只读查询）。
	 */
	@GetMapping("/inner/stk/batches/{batchNo}/passport")
	ApiResult<java.util.Map<String, Object>> batchPassport(@PathVariable("batchNo") String batchNo);

}