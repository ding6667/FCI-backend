package com.fci.stk.controller;


import com.fci.common.api.ApiResult;
import com.fci.stk.api.AvailableQty;
import com.fci.stk.api.BatchCreateCmd;
import com.fci.stk.api.BatchSummaryVO;
import com.fci.stk.api.ColdChainSummaryVO;
import com.fci.stk.api.InventoryItem;
import com.fci.stk.api.LockedQty;
import com.fci.stk.api.NearestBatchVO;
import com.fci.stk.api.ReplenishFactor;
import com.fci.stk.api.StkDeductCmd;
import com.fci.stk.api.StkLockCmd;
import com.fci.stk.api.StkReleaseCmd;
import com.fci.stk.api.StockAdjustCmd;
import com.fci.stk.dto.vo.BatchVO;
import com.fci.stk.dto.vo.LockResult;
import com.fci.stk.entity.TBatch;
import com.fci.stk.entity.TColdChainRecord;
import com.fci.stk.entity.TInventory;
import com.fci.stk.entity.TInventoryLock;
import com.fci.stk.repository.BatchRepository;
import com.fci.stk.repository.ColdChainRecordRepository;
import com.fci.stk.repository.InventoryLockRepository;
import com.fci.stk.repository.InventoryRepository;
import com.fci.stk.service.BatchPassportService;
import com.fci.stk.service.BatchService;
import com.fci.stk.service.contract.BatchLifecycleService;
import com.fci.stk.service.contract.StockContractService;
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

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 库存域内部接口，仅服务间调用（/inner/stk/**），实现
 * {@link com.fci.stk.api.RemoteStkBatchService} 契约，供 fci-pur 验收入库、
 * fci-store/fci-omp 查可用量、fci-art 查批次汇总与锁定量、fci-oms 锁定/扣减/释放消费。
 * 批次创建/入库与库存汇总契约统一返回 {@link ApiResult} 响应壳，Feign 端取 data；
 * 其余查询与锁定接口仍为裸 JSON。
 *
 * @author fci
 */
@RestController

@RequiredArgsConstructor
@Tag(name = "内部接口")
public class InnerStkController {

	private static final byte LOCK_STATUS_LOCKING = 0;

	private final StockContractService stockContractService;

	private final BatchLifecycleService batchLifecycleService;

	private final BatchService batchService;

	private final InventoryRepository inventoryRepository;

	private final InventoryLockRepository inventoryLockRepository;

	private final BatchRepository batchRepository;

	private final ColdChainRecordRepository coldChainRecordRepository;

	private final BatchPassportService batchPassportService;

	@PostMapping("/inner/stk/batch/create")
	@Operation(summary = "验收合格行生成批次（BR-12，批次号由库存域生成）")
	public ApiResult<BatchSummaryVO> createBatch(@Valid @RequestBody BatchCreateCmd cmd) {
		return ApiResult.ok(stockContractService.createBatchForReceipt(cmd));
	}

	@PostMapping("/inner/stk/batch/stock-in")
	@Operation(summary = "批次入库并写库存流水（stk_inventory_log type=1）")
	public ApiResult<Void> stockIn(@Valid @RequestBody StockAdjustCmd cmd) {
		stockContractService.stockInFromReceipt(cmd);
		return ApiResult.ok();
	}

	@GetMapping("/inner/stk/inventory")
	@Operation(summary = "按 SKU×门店查询库存汇总（补货建议引用）")
	public ApiResult<Map<String, Object>> getInventory(
			@Parameter(description = "SKU ID", example = "1") @RequestParam(value = "skuId", required = false,
					defaultValue = "1") Long skuId,
			@Parameter(description = "门店ID", example = "1") @RequestParam(value = "storeId", required = false,
					defaultValue = "1") Long storeId) {
		TInventory inventory = inventoryRepository.findBySkuIdAndStoreId(skuId, storeId).orElse(null);
		if (inventory == null) {
			return ApiResult.ok(null);
		}
		Map<String, Object> data = new LinkedHashMap<>();
		data.put("skuId", inventory.getSkuId());
		data.put("storeId", inventory.getStoreId());
		data.put("warehouseQty", inventory.getWarehouseQty());
		data.put("shelfQty", inventory.getShelfQty());
		data.put("frozenQty", inventory.getFrozenQty());
		data.put("availableQty", inventory.getShelfQty().subtract(inventory.getFrozenQty()));
		data.put("inTransitQty", inventory.getInTransitQty());
		data.put("safetyQty", inventory.getSafetyQty());
		data.put("warnFlag", inventory.getWarnFlag());
		return ApiResult.ok(data);
	}

	@GetMapping("/inner/stk/inventory/by-store")
	@Operation(summary = "按门店查询全部 SKU 库存（补货建议引用）")
	public ApiResult<List<InventoryItem>> listByStore(
			@Parameter(description = "门店ID", example = "1") @RequestParam(value = "storeId", required = false,
					defaultValue = "1") Long storeId) {
		return ApiResult.ok(inventoryRepository.findByStoreId(storeId)
			.stream()
			.map(inventory -> new InventoryItem(inventory.getSkuId(),
					inventory.getShelfQty().subtract(inventory.getFrozenQty()), inventory.getSafetyQty()))
			.toList());
	}

	@GetMapping("/inner/stk/replenish-factors")
	@Operation(summary = "补货建议因子（在库/安全库存/近效期可售/近7日销量），供 fci-pur 计算补货建议")
	public ApiResult<List<ReplenishFactor>> replenishFactors(
			@Parameter(description = "门店ID", example = "1") @RequestParam(value = "storeId", required = false,
					defaultValue = "1") Long storeId) {
		return ApiResult.ok(stockContractService.buildReplenishFactors(storeId));
	}

	@GetMapping("/inner/stk/available")
	@Operation(summary = "SKU×门店可用量（供 fci-store/fci-omp 可售校验）")
	public AvailableQty available(
			@Parameter(description = "SKU ID", example = "1") @RequestParam(value = "skuId", required = false,
					defaultValue = "1") Long skuId,
			@Parameter(description = "门店ID", example = "1") @RequestParam(value = "storeId", required = false,
					defaultValue = "1") Long storeId) {
		return inventoryRepository.findBySkuIdAndStoreId(skuId, storeId)
			.map(inventory -> new AvailableQty(inventory.getSkuId(), inventory.getStoreId(),
					inventory.getShelfQty().subtract(inventory.getFrozenQty()), inventory.getFrozenQty(),
					inventory.getSafetyQty()))
			.orElseGet(() -> new AvailableQty(skuId, storeId, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
	}

	@GetMapping("/inner/stk/batches/summary")
	@Operation(summary = "SKU×门店在库批次汇总（剩余效期升序，供 fci-art 效期/批次引用）")
	public List<BatchSummaryVO> batchSummary(
			@Parameter(description = "SKU ID", example = "1") @RequestParam(value = "skuId", required = false,
					defaultValue = "1") Long skuId,
			@Parameter(description = "门店ID", example = "1") @RequestParam(value = "storeId", required = false,
					defaultValue = "1") Long storeId) {
		return batchLifecycleService.listByExpiry(skuId, storeId);
	}

	@GetMapping("/inner/stk/sku/{skuId}/locked-qty")
	@Operation(summary = "SKU 锁定中库存汇总（供 fci-art 可售/库存口径引用）")
	public LockedQty lockedQty(
			@Parameter(description = "SKU ID", example = "1") @PathVariable("skuId") Long skuId) {
		BigDecimal locked = inventoryLockRepository.findBySkuIdAndStatus(skuId, LOCK_STATUS_LOCKING)
			.stream()
			.map(TInventoryLock::getLockQty)
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		return new LockedQty(skuId, locked);
	}

	@GetMapping("/inner/stk/batches/{batchId}")
	@Operation(summary = "批次详情（供 fci-oms 锁定/扣减前校验批次效期与在库量）")
	public BatchVO batchDetail(
			@Parameter(description = "批次ID", example = "1") @PathVariable("batchId") Long batchId) {
		return batchService.getById(batchId);
	}

	@PostMapping("/inner/stk/batches/lock")
	@Operation(summary = "锁定库存（BR-03 防超卖、BR-11 近效期分摊，返回逐批锁定回执）")
	public ApiResult<List<LockResult>> lockBatch(@Valid @RequestBody StkLockCmd cmd) {
		return ApiResult.ok(stockContractService.lockInventory(cmd.getSkuId(), cmd.getStoreId(), cmd.getQty(),
				cmd.getOrderId(), cmd.getOrderNo()));
	}

	@PostMapping("/inner/stk/inventory/deduct")
	@Operation(summary = "扣减库存（订单已支付，锁定结转已扣减）")
	public ApiResult<Void> deductInventory(@Valid @RequestBody StkDeductCmd cmd) {
		stockContractService.deductInventory(cmd.getOrderId(), cmd.getOrderNo());
		return ApiResult.ok();
	}

	@PostMapping("/inner/stk/inventory/release")
	@Operation(summary = "整单释放库存（取消/超时，返回释放行数）")
	public ApiResult<Integer> releaseByOrder(@Valid @RequestBody StkReleaseCmd cmd) {
		return ApiResult.ok(stockContractService.releaseByOrder(cmd.getOrderId(), cmd.getReason()));
	}

	@GetMapping("/inner/stk/batches/nearest")
	@Operation(summary = "I9 该 SKU×门店 剩余效期最近的可用批次（无可用批次 data=null）")
	public ApiResult<NearestBatchVO> nearestBatch(@RequestParam("skuId") Long skuId, @RequestParam("storeId") Long storeId) {
		if (skuId == null || storeId == null) {
			return ApiResult.ok(null);
		}
		TBatch hit = batchRepository.findBySkuIdAndStoreIdOrderByExpireDateAsc(skuId, storeId).stream()
			.filter(b -> b.getStatus() != null && b.getStatus() != 3 && b.getStatus() != 4 && b.getStatus() != 5)
			.filter(b -> b.getAvailableQty() != null && b.getAvailableQty().signum() > 0)
			.findFirst()
			.orElse(null);
		if (hit == null) {
			return ApiResult.ok(null);
		}
		boolean near = (hit.getNearExpiryFlag() != null && hit.getNearExpiryFlag() == 1)
				|| (hit.getStatus() != null && (hit.getStatus() == 1 || hit.getStatus() == 2));
		return ApiResult.ok(new NearestBatchVO(hit.getId(), hit.getBatchNo(), hit.getRemainingDays(), hit.getExpireDate(),
				near, hit.getDiscountRate(), hit.getStatus() == null ? null : hit.getStatus().intValue()));
	}

	@GetMapping("/inner/stk/cold-chain/summary")
	@Operation(summary = "I10 批次冷链温度区间摘要")
	public ApiResult<ColdChainSummaryVO> coldChainSummary(@RequestParam("batchId") Long batchId) {
		if (batchId == null) {
			return ApiResult.ok(null);
		}
		List<TColdChainRecord> records = coldChainRecordRepository.query(null, null, batchId, null, null);
		if (records == null || records.isEmpty()) {
			return ApiResult.ok(null);
		}
		java.math.BigDecimal min = null;
		java.math.BigDecimal max = null;
		int alerts = 0;
		for (TColdChainRecord r : records) {
			if (r.getTemperature() != null) {
				min = min == null ? r.getTemperature() : min.min(r.getTemperature());
				max = max == null ? r.getTemperature() : max.max(r.getTemperature());
			}
			if (r.getAlertFlag() != null && r.getAlertFlag() == 1) {
				alerts++;
			}
		}
		return ApiResult.ok(new ColdChainSummaryVO(min, max, alerts, records.size()));
	}

	@GetMapping("/inner/stk/batches/{batchNo}/passport")
	@Operation(summary = "I17 批次溯源护照（供 AI 问果只读查询）")
	public ApiResult<Object> batchPassport(@PathVariable("batchNo") String batchNo) {
		return ApiResult.ok(batchPassportService.passport(batchNo));
	}

}