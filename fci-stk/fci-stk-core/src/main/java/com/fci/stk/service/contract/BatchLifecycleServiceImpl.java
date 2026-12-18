package com.fci.stk.service.contract;

import cn.hutool.core.util.StrUtil;
import com.fci.art.api.RemoteArtService;
import com.fci.art.api.SkuInfoVO;
import com.fci.common.api.ApiResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.stk.api.BatchSummaryVO;
import com.fci.stk.dto.vo.BatchTraceVO;
import com.fci.pur.api.PurchaseOrderSummaryVO;
import com.fci.pur.api.ReceiptSummaryVO;
import com.fci.pur.api.RemotePurchaseService;
import com.fci.pur.api.SupplierSummaryVO;
import com.fci.stk.entity.TBatch;
import com.fci.stk.entity.TInventoryLock;
import com.fci.stk.repository.BatchRepository;
import com.fci.stk.repository.InventoryLockRepository;
import com.fci.stk.repository.InventoryLogRepository;
import com.fci.stk.repository.StocktakeItemRepository;
import cn.hutool.json.JSONUtil;
import com.fci.omp.api.service.RemoteOmpService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 批次生命周期契约实现（BatchService 方法级契约、BR-05/BR-11/BR-12/BR-13）。
 *
 * @author fci
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class BatchLifecycleServiceImpl implements BatchLifecycleService {

	private static final int DEFAULT_NEAR_EXPIRY_DAYS = 3;

	private static final byte STATUS_IN_STOCK = 0;

	private static final byte STATUS_NEAR_EXPIRY = 1;

	private static final byte STATUS_STOP_SALE = 3;

	private final BatchRepository batchRepository;

	private final InventoryLockRepository lockRepository;

	private final InventoryLogRepository inventoryLogRepository;

	private final StocktakeItemRepository stocktakeItemRepository;

	private final RemotePurchaseService remotePurchaseService;

	private final RemoteOmpService remoteOmpService;

	private final RemoteArtService remoteArtService;

	@Override
	public List<BatchSummaryVO> listByExpiry(Long skuId, Long storeId) {
		return batchRepository.findBySkuIdAndStoreIdOrderByExpireDateAsc(skuId, storeId)
			.stream()
			.filter(batch -> batch.getStatus() != STATUS_STOP_SALE)
			.map(this::toSummary)
			.toList();
	}

	@Override
	public List<BatchSummaryVO> scanNearExpiry(Long storeId) {
		// BR-13：临期阈值按 ART 品类配置动态获取，逐批次判定（失败回退默认 3 天）
		List<BatchSummaryVO> result = new ArrayList<>();
		for (TBatch batch : batchRepository.findByStoreIdOrderByExpireDateAsc(storeId)) {
			if (batch.getStatus() != STATUS_IN_STOCK && batch.getStatus() != STATUS_NEAR_EXPIRY) {
				continue;
			}
			int threshold = resolveNearExpiryDays(batch.getSkuId());
			if (batch.getRemainingDays() != null && batch.getRemainingDays() <= threshold) {
				result.add(toSummary(batch));
			}
		}
		return result;
	}

	/**
	 * 取品类临期阈值（BR-13）。STK 批次未持久化 categoryId，暂以 SKU 维度向 ART 兜底查询，
	 * 查不到或跨域异常时回退默认 3 天，避免阻断扫描。
	 */
	private int resolveNearExpiryDays(Long skuId) {
		try {
			ApiResult<SkuInfoVO> skuResult = remoteArtService.getSku(skuId);
			SkuInfoVO sku = skuResult == null ? null : skuResult.getData();
			if (sku == null) {
				return DEFAULT_NEAR_EXPIRY_DAYS;
			}
			ApiResult<Integer> daysResult = remoteArtService.getNearExpiryDays(skuId);
			Integer days = daysResult == null ? null : daysResult.getData();
			return days == null || days <= 0 ? DEFAULT_NEAR_EXPIRY_DAYS : days;
		}
		catch (RuntimeException e) {
			log.warn("获取品类临期阈值失败，回退默认 {} 天，skuId={}", DEFAULT_NEAR_EXPIRY_DAYS, skuId, e);
			return DEFAULT_NEAR_EXPIRY_DAYS;
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public int refreshRemainingDays() {
		LocalDate today = LocalDate.now();
		int updated = 0;
		for (TBatch batch : batchRepository.findAll()) {
			if (batch.getStatus() == STATUS_STOP_SALE) {
				continue;
			}
			int remaining = (int) java.time.temporal.ChronoUnit.DAYS.between(today, batch.getExpireDate());
			byte flag = remaining <= DEFAULT_NEAR_EXPIRY_DAYS ? (byte) 1 : (byte) 0;
			if (batch.getRemainingDays() != remaining || batch.getNearExpiryFlag() != flag) {
				batch.setRemainingDays(remaining);
				batch.setNearExpiryFlag(flag);
				batch.setUpdateTime(LocalDateTime.now());
				if (flag == 1 && batch.getStatus() == STATUS_IN_STOCK) {
					batch.setStatus(STATUS_NEAR_EXPIRY);
				}
				batchRepository.save(batch);
				updated++;
			}
		}
		return updated;
	}

	@Override
	public BatchTraceVO traceBatch(String batchNo) {
		if (StrUtil.isBlank(batchNo)) {
			throw new BizException(ErrorCode.COMMON_400, "批次号不能为空");
		}
		TBatch batch = batchRepository.findByBatchNo(batchNo)
			.orElseThrow(() -> new BizException("BAT_001", "批次不存在：" + batchNo));
		BatchTraceVO vo = new BatchTraceVO();
		vo.setBatchId(batch.getId());
		vo.setBatchNo(batch.getBatchNo());
		vo.setSkuId(batch.getSkuId());
		vo.setStoreId(batch.getStoreId());
		vo.setStatus(batch.getStatus());

		// BR-12 上游追溯：跨域调用 fci-pur（Feign，摘要字段以 Map 透传）
		if (batch.getSupplierId() != null) {
			SupplierSummaryVO supplier = remotePurchaseService.getSupplier(batch.getSupplierId()).getData();
			vo.setSupplier(toMap(supplier));
		}
		if (batch.getReceiptId() != null) {
			ReceiptSummaryVO receipt = remotePurchaseService.getReceipt(batch.getReceiptId()).getData();
			vo.setReceipt(toMap(receipt));
		}
		if (batch.getPoId() != null) {
			PurchaseOrderSummaryVO po = remotePurchaseService.getPurchaseOrder(batch.getPoId()).getData();
			vo.setPurchaseOrder(toMap(po));
		}
		vo.setAffectedOrderIds(collectAffectedOrderIds(batchNo));
		return vo;
	}

	@Override
	public List<Long> listAffectedOrders(String batchNo) {
		if (batchRepository.findAllByBatchNo(batchNo).isEmpty()) {
			throw new BizException("BAT_001", "批次不存在：" + batchNo);
		}
		return collectAffectedOrderIds(batchNo);
	}

	/**
	 * 召回受影响订单并集（#8）：同一批次号跨门店的所有批次，其锁定订单取并集去重
	 * （BR-12 同号跨店追溯），避免仅按单一批次漏召回。
	 */
	private List<Long> collectAffectedOrderIds(String batchNo) {
		List<Long> batchIds = batchRepository.findAllByBatchNo(batchNo).stream()
			.map(TBatch::getId)
			.toList();
		if (batchIds.isEmpty()) {
			return List.of();
		}
		return batchIds.stream()
			.flatMap(id -> lockRepository.findByBatchId(id).stream())
			.map(TInventoryLock::getOrderId)
			.filter(Objects::nonNull)
			.distinct()
			.toList();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void markStopSale(String batchNo, String reason) {
		TBatch batch = batchRepository.findByBatchNo(batchNo)
			.orElseThrow(() -> new BizException("BAT_001", "批次不存在：" + batchNo));
		if (batch.getStatus() != STATUS_IN_STOCK && batch.getStatus() != STATUS_NEAR_EXPIRY
				&& batch.getStatus() != 2) {
			throw new BizException("BAT_002", "批次状态不允许停售：" + batch.getStatus());
		}
		batch.setStatus(STATUS_STOP_SALE);
		batch.setUpdateTime(LocalDateTime.now());
		batchRepository.save(batch);
		// BR-18 保守下发：主事务提交后通知渠道下架，失败仅记日志不阻断停售
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					notifyOffShelf(batch.getSkuId(), batch.getStoreId());
				}
			});
		}
		else {
			notifyOffShelf(batch.getSkuId(), batch.getStoreId());
		}
	}

	private void notifyOffShelf(Long skuId, Long storeId) {
		try {
			remoteOmpService.offShelf(skuId, storeId);
		}
		catch (RuntimeException e) {
			log.warn("停售通知渠道下架失败，skuId={}, storeId={}", skuId, storeId, e);
		}
	}

	private BatchSummaryVO toSummary(TBatch batch) {
		BatchSummaryVO vo = new BatchSummaryVO();
		vo.setId(batch.getId());
		vo.setBatchNo(batch.getBatchNo());
		vo.setSkuId(batch.getSkuId());
		vo.setStoreId(batch.getStoreId());
		vo.setSupplierId(batch.getSupplierId());
		vo.setGrade(batch.getGrade());
		vo.setInQty(batch.getInQty());
		vo.setAvailableQty(batch.getAvailableQty());
		vo.setExpireDate(batch.getExpireDate());
		vo.setRemainingDays(batch.getRemainingDays());
		vo.setStatus(batch.getStatus());
		return vo;
	}

	private Map<String, Object> toMap(Object value) {
		if (value == null) {
			return null;
		}
		return JSONUtil.parseObj(JSONUtil.toJsonStr(value));
	}

}