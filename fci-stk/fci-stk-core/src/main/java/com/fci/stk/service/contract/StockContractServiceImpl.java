package com.fci.stk.service.contract;

import cn.hutool.core.util.StrUtil;
import com.fci.art.api.RemoteArtService;
import com.fci.art.api.SkuInfoVO;
import com.fci.common.api.ApiResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.employee.api.dto.ApprovalBrief;
import com.fci.employee.api.service.RemoteEmployeeService;
import com.fci.fin.api.RemoteFinService;
import com.fci.fin.dto.BiDtos.BatchWasteUpsertCmd;
import com.fci.fin.dto.CostDtos.SkuCostVO;
import com.fci.omp.api.service.RemoteOmpService;
import com.fci.stk.api.ReplenishFactor;
import com.fci.stk.dto.vo.LockResult;
import com.fci.stk.dto.cmd.WasteRecordSaveCmd;
import com.fci.stk.entity.TBatch;
import com.fci.stk.entity.TInventory;
import com.fci.stk.entity.TInventoryLock;
import com.fci.stk.entity.TInventoryLog;
import com.fci.stk.entity.TWasteRecord;
import com.fci.stk.repository.BatchRepository;
import com.fci.stk.repository.InventoryLockRepository;
import com.fci.stk.repository.InventoryLogRepository;
import com.fci.stk.repository.InventoryRepository;
import com.fci.stk.repository.WasteRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 库存契约实现（InventoryService 方法级契约、BR-03/BR-11/BR-16）。
 *
 * <p>
 * 防超卖口径：批次数与库存汇总数在同一个本地事务内变更（分库单库），
 * 跨渠道可售量最终一致由渠道同步服务承担（BR-18 保守下发，TODO 占位）。
 * </p>
 *
 * @author fci
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class StockContractServiceImpl implements StockContractService {

	private static final DateTimeFormatter LOCK_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

	private static final DateTimeFormatter WASTE_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

	private static final int RELEASE_DELAY_MINUTES = 10;

	private static final byte BATCH_STATUS_IN_STOCK = 0;

	private static final byte BATCH_STATUS_NEAR_EXPIRY = 1;

	private static final byte BATCH_STATUS_DISCOUNTING = 2;

	private static final byte LOCK_STATUS_LOCKING = 0;

	private static final byte LOCK_STATUS_DEDUCTED = 1;

	private static final byte LOCK_STATUS_RELEASED = 2;

	private static final byte LOG_LOCK = 3;

	private static final byte LOG_DEDUCT = 2;

	private static final byte LOG_RELEASE = 4;

	private static final byte LOG_WASTE = 7;

	private static final byte WASTE_TYPE_SCRAP = 1;

	private static final int REPLENISH_NEAR_EXPIRY_DAYS = 3;

	private static final int REPLENISH_SALES_WINDOW_DAYS = 7;

	private final BatchRepository batchRepository;

	private final InventoryRepository inventoryRepository;

	private final InventoryQtyAdjuster inventoryQtyAdjuster;

	private final InventoryLockRepository lockRepository;

	private final InventoryLogRepository inventoryLogRepository;

	private final WasteRecordRepository wasteRecordRepository;

	private final RemoteOmpService remoteOmpService;

	private final RemoteArtService remoteArtService;

	private final RemoteFinService remoteFinService;

	private final RemoteEmployeeService remoteEmployeeService;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public List<LockResult> lockInventory(Long skuId, Long storeId, BigDecimal quantity, Long orderId,
			String orderNo) {
		if (skuId == null || storeId == null || quantity == null || quantity.signum() <= 0 || orderId == null) {
			throw new BizException(ErrorCode.COMMON_400, "锁定参数不完整");
		}
		validateSkuOnSale(skuId);
		List<TBatch> batches = batchRepository
			.findBySkuIdAndStoreIdAndStatusOrderByRemainingDaysAsc(skuId, storeId, BATCH_STATUS_IN_STOCK);
		// BR-11：临期与折价中批次同样可参与分摊，按剩余效期升序合并
		List<TBatch> nearExpiry = batchRepository
			.findBySkuIdAndStoreIdAndStatusOrderByRemainingDaysAsc(skuId, storeId, BATCH_STATUS_NEAR_EXPIRY);
		List<TBatch> discounting = batchRepository
			.findBySkuIdAndStoreIdAndStatusOrderByRemainingDaysAsc(skuId, storeId, BATCH_STATUS_DISCOUNTING);
		List<TBatch> candidates = new ArrayList<>();
		candidates.addAll(batches);
		candidates.addAll(nearExpiry);
		candidates.addAll(discounting);

		BigDecimal remaining = quantity;
		LocalDateTime now = LocalDateTime.now();
		List<LockResult> results = new ArrayList<>();
		for (TBatch batch : candidates) {
			if (remaining.signum() <= 0) {
				break;
			}
			BigDecimal take = batch.getAvailableQty().min(remaining);
			if (take.signum() <= 0) {
				continue;
			}
			batch.setAvailableQty(batch.getAvailableQty().subtract(take));
			batch.setLockedQty(batch.getLockedQty().add(take));
			batch.setUpdateTime(now);
			batchRepository.save(batch);

			TInventoryLock lock = new TInventoryLock();
			lock.setLockNo("LK" + LocalDateTime.now().format(LOCK_NO_FMT)
					+ String.format("%04d", ThreadLocalRandom.current().nextInt(10000)));
			lock.setOrderId(orderId);
			lock.setOrderNo(orderNo);
			lock.setBatch(batch);
			lock.setSkuId(batch.getSkuId());
			lock.setStoreId(batch.getStoreId());
			lock.setLockQty(take);
			lock.setReleasedQty(BigDecimal.ZERO);
			lock.setDeductedQty(BigDecimal.ZERO);
			lock.setLockTime(now);
			lock.setReleaseTime(now.plus(RELEASE_DELAY_MINUTES, ChronoUnit.MINUTES));
			lock.setStatus(LOCK_STATUS_LOCKING);
			lock.setCreateTime(now);
			lock.setUpdateTime(now);
			lock.setIsDeleted(0);
			lockRepository.save(lock);

			writeLog(batch.getSkuId(), batch.getStoreId(), batch.getId(), LOG_LOCK,
					batch.getAvailableQty().add(take), take.negate(), batch.getAvailableQty(), "ORDER", orderNo, null,
					"订单锁定批次 " + batch.getBatchNo());
			results.add(new LockResult(lock.getId(), lock.getLockNo(), batch.getId(), batch.getSkuId(), take,
					batch.getRemainingDays()));
			remaining = remaining.subtract(take);
		}
		if (remaining.signum() > 0) {
			// INV_001：库存不足（BR-03 防超卖，宁可少卖）
			throw new BizException("INV_001", "库存不足：需求 " + quantity + "，缺口 " + remaining);
		}
		// 汇总联动：锁定成功部分累加到冻结量（无对应汇总行时安全跳过）
		inventoryQtyAdjuster.adjust(skuId, storeId, BigDecimal.ZERO, quantity, BigDecimal.ZERO, false);
		return results;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void deductInventory(Long orderId, String orderNo) {
		List<TInventoryLock> locks = lockRepository.findByOrderIdAndStatus(orderId, LOCK_STATUS_LOCKING);
		if (locks.isEmpty()) {
			// INV_003：锁定记录不存在
			throw new BizException("INV_003", "订单无锁定中的库存记录：" + orderNo);
		}
		LocalDateTime now = LocalDateTime.now();
		for (TInventoryLock lock : locks) {
			TBatch batch = lock.getBatch();
			BigDecimal qty = lock.getLockQty();
			batch.setLockedQty(batch.getLockedQty().subtract(qty));
			batch.setSoldQty(batch.getSoldQty().add(qty));
			batch.setUpdateTime(now);
			if (batch.getAvailableQty().signum() == 0 && batch.getLockedQty().signum() == 0) {
				batch.setStatus((byte) 4);
			}
			batchRepository.save(batch);

			// 汇总联动（按现有口径）：在架量与冻结量同减；available 由 shelf−frozen 重算
			TInventory inventory = inventoryQtyAdjuster.adjust(lock.getSkuId(), lock.getStoreId(),
					qty.negate(), qty.negate(), BigDecimal.ZERO, false);
			if (inventory != null) {
				writeLog(lock.getSkuId(), lock.getStoreId(), batch.getId(), LOG_DEDUCT,
						inventory.getShelfQty().add(qty), qty.negate(), inventory.getShelfQty(), "ORDER", orderNo,
						null, "订单扣减 " + lock.getLockNo());
			}
			lock.setDeductedQty(qty);
			lock.setStatus(LOCK_STATUS_DEDUCTED);
			lock.setUpdateTime(now);
			lockRepository.save(lock);
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public int releaseByOrder(Long orderId, String reason) {
		List<TInventoryLock> locks = lockRepository.findByOrderIdAndStatus(orderId, LOCK_STATUS_LOCKING);
		LocalDateTime now = LocalDateTime.now();
		for (TInventoryLock lock : locks) {
			TBatch batch = lock.getBatch();
			BigDecimal qty = lock.getLockQty();
			batch.setLockedQty(batch.getLockedQty().subtract(qty));
			batch.setAvailableQty(batch.getAvailableQty().add(qty));
			batch.setUpdateTime(now);
			batchRepository.save(batch);

			// 汇总联动：冻结量回落到释放量（在架量不变）
			TInventory inventory = inventoryQtyAdjuster.adjust(lock.getSkuId(), lock.getStoreId(),
					BigDecimal.ZERO, qty.negate(), BigDecimal.ZERO, false);
			if (inventory != null) {
				writeLog(lock.getSkuId(), lock.getStoreId(), batch.getId(), LOG_RELEASE,
						inventory.getShelfQty(), qty, inventory.getShelfQty(), "ORDER",
						lock.getOrderNo(), null, "释放锁定 " + lock.getLockNo() + "：" + reason);
			}
			lock.setReleasedQty(qty);
			lock.setStatus(LOCK_STATUS_RELEASED);
			lock.setReleaseReason(reason);
			lock.setUpdateTime(now);
			lockRepository.save(lock);
		}
		return locks.size();
	}

	@Override
	public BigDecimal calcSellable(Long skuId, Long storeId, String channel) {
		// 渠道分配比例取自 OMP 渠道分配配置（t_channel_alloc.alloc_ratio，缺省 1）
		ApiResult<BigDecimal> ratioResult = remoteOmpService.channelRatio(skuId, storeId, channel);
		BigDecimal ratio = ratioResult == null ? BigDecimal.ONE : ratioResult.getData();
		return inventoryRepository.findBySkuIdAndStoreId(skuId, storeId)
			.map(inventory -> inventory.getShelfQty()
				.subtract(inventory.getFrozenQty())
				.subtract(inventory.getSafetyQty())
				.multiply(ratio)
				.max(BigDecimal.ZERO))
			.orElse(BigDecimal.ZERO);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long recordWaste(WasteRecordSaveCmd cmd) {
		// STK_001：报损须先审批。优先 approvalId（主键），否则按 approvalNo 解析审批记录并校验通过
		Long resolvedApprovalId = resolveApprovalId(cmd.getApprovalId(), cmd.getApprovalNo());
		if (cmd.getBatchId() == null) {
			throw new BizException(ErrorCode.COMMON_400, "报损必须关联批次");
		}
		TBatch batch = batchRepository.findById(cmd.getBatchId())
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "批次不存在"));
		if (batch.getAvailableQty().compareTo(cmd.getWasteQty()) < 0) {
			// STK_002：损耗量超过在库量
			throw new BizException("STK_002", "损耗量超过批次在库量：" + batch.getAvailableQty());
		}
		LocalDateTime now = LocalDateTime.now();
		TWasteRecord record = new TWasteRecord();
		record.setWasteNo("WS" + LocalDate.now().format(WASTE_NO_FMT)
				+ String.format("%04d", ThreadLocalRandom.current().nextInt(10000)));
		record.setStoreId(cmd.getStoreId());
		record.setSkuId(cmd.getSkuId());
		record.setBatch(batch);
		record.setTargetSkuId(cmd.getTargetSkuId());
		record.setWasteType(cmd.getWasteType() == null ? WASTE_TYPE_SCRAP : cmd.getWasteType().byteValue());
		record.setWasteQty(cmd.getWasteQty());
		record.setNetWeight(cmd.getNetWeight());
		if (batch != null) {
			// 成本补齐：优先取批次快照成本，缺失时跨域取 FIN 最新成本（失败降级为 null）
			BigDecimal unitCost = batch.getCostPrice() != null ? batch.getCostPrice()
					: fetchLatestCost(cmd.getSkuId(), cmd.getStoreId());
			record.setUnitCost(unitCost);
			batch.setAvailableQty(batch.getAvailableQty().subtract(cmd.getWasteQty()));
			batch.setWasteQty(batch.getWasteQty().add(cmd.getWasteQty()));
			batch.setUpdateTime(now);
			if (batch.getAvailableQty().signum() == 0 && batch.getLockedQty().signum() == 0) {
				batch.setStatus((byte) 5);
			}
			batchRepository.save(batch);
			// 汇总联动：报损从在架量扣减，available 随之减少（无对应汇总行时安全跳过）
			inventoryQtyAdjuster.adjust(batch.getSkuId(), batch.getStoreId(), cmd.getWasteQty().negate(),
					BigDecimal.ZERO, BigDecimal.ZERO, false);
		}
		record.setWasteAmount(record.getUnitCost() == null ? BigDecimal.ZERO
				: cmd.getWasteQty().multiply(record.getUnitCost()).setScale(2, java.math.RoundingMode.HALF_UP));
		record.setReasonCode(cmd.getReasonCode());
		record.setEvidenceUrl(cmd.getEvidenceUrl());
		record.setApprovalId(resolvedApprovalId);
		record.setOperatorEmpId(cmd.getOperatorEmpId());
		record.setOccurTime(cmd.getOccurTime() == null ? now : cmd.getOccurTime());
		record.setHandleStatus((byte) 0);
		record.setCreateTime(now);
		record.setUpdateTime(now);
		record.setIsDeleted(0);
		wasteRecordRepository.save(record);

		if (batch != null) {
			writeLog(cmd.getSkuId(), cmd.getStoreId(), batch.getId(), LOG_WASTE,
					batch.getAvailableQty().add(cmd.getWasteQty()), cmd.getWasteQty().negate(),
					batch.getAvailableQty(), "WASTE", record.getWasteNo(), cmd.getOperatorEmpId(),
					"报损 " + record.getWasteNo());
			// 上报批次损耗 BI 宽表（失败仅告警，不阻断报损入账）
			reportBatchWaste(batch, record, cmd);
		}
		return record.getId();
	}

	/**
	 * 锁定前校验 SKU 存在且在售：远程异常降级放行（不阻断主流程），
	 * 服务可达但 SKU 不存在/已下架则按 INV_002 拦截。
	 */
	private void validateSkuOnSale(Long skuId) {
		try {
			ApiResult<SkuInfoVO> skuResult = remoteArtService.getSku(skuId);
			SkuInfoVO sku = skuResult == null ? null : skuResult.getData();
			if (sku == null) {
				throw new BizException("INV_002", "SKU 不存在或不可售：" + skuId);
			}
			if (sku.getStatus() != null && sku.getStatus() == 3) {
				throw new BizException("INV_002", "SKU 已下架，禁止锁定：" + skuId);
			}
		}
		catch (BizException e) {
			throw e;
		}
		catch (RuntimeException e) {
			log.warn("校验 SKU 存在/在售失败，降级继续锁定，skuId={}", skuId, e);
		}
	}

	/**
	 * 依据审批单号向 employee 域查询是否审批通过。
	 * 返回 TRUE=已通过、FALSE=未通过、null=跨域不可达/未命中（由调用方降级为原“非空”判断）。
	 */
	private Boolean queryApprovalPassed(Long approvalId) {
		if (approvalId == null) {
			return Boolean.FALSE;
		}
		try {
			ApiResult<Boolean> result = remoteEmployeeService.checkApproved(String.valueOf(approvalId));
			if (result != null && ApiResult.SUCCESS_CODE.equals(result.getCode())) {
				return Boolean.TRUE.equals(result.getData());
			}
			log.warn("报损审批校验未命中，降级按审批单非空放行 approvalId={} code={}", approvalId,
					result == null ? "null" : result.getCode());
			return null;
		}
		catch (RuntimeException e) {
			log.warn("报损审批校验不可达，降级按审批单非空放行 approvalId={}", approvalId, e);
			return null;
		}
	}

	/**
	 * 解析并校验报损审批：approvalId 优先（沿用原主键校验），否则按 approvalNo 查审批记录并要求已通过。
	 * 返回用于落库的 approve 主键 approvalId。
	 */
	private Long resolveApprovalId(Long approvalId, String approvalNo) {
		if (approvalId != null) {
			Boolean approved = queryApprovalPassed(approvalId);
			if (Boolean.FALSE.equals(approved)) {
				throw new BizException("INV_006", "报损审批未通过");
			}
			if (approved == null) {
				log.warn("报损审批校验不可达，降级按审批单号非空放行 approvalId={}", approvalId);
			}
			return approvalId;
		}
		if (StrUtil.isNotBlank(approvalNo)) {
			ApprovalBrief brief = fetchApprovalBrief(approvalNo);
			if (brief == null) {
				throw new BizException("STK_001", "审批单不存在或不可用：" + approvalNo);
			}
			if (!Integer.valueOf(1).equals(brief.approveResult())) {
				throw new BizException("INV_006", "报损审批未通过：" + approvalNo);
			}
			return brief.id();
		}
		throw new BizException("STK_001", "报损未经审批，不得入账");
	}

	private ApprovalBrief fetchApprovalBrief(String approvalNo) {
		try {
			ApiResult<ApprovalBrief> result = remoteEmployeeService.getApprovalByNo(approvalNo);
			if (result != null && ApiResult.SUCCESS_CODE.equals(result.getCode())) {
				return result.getData();
			}
			log.warn("查询审批记录未命中 approvalNo={} code={}", approvalNo, result == null ? "null" : result.getCode());
			return null;
		}
		catch (RuntimeException e) {
			log.warn("查询审批记录调用员工域失败 approvalNo={}", approvalNo, e);
			return null;
		}
	}

	/**
	 * 取 FIN 最新成本用于成本补齐，远程异常降级返回 null。
	 */
	private BigDecimal fetchLatestCost(Long skuId, Long storeId) {
		try {
			ApiResult<SkuCostVO> costResult = remoteFinService.latestCost(skuId, storeId);
			SkuCostVO cost = costResult == null ? null : costResult.getData();
			return cost == null ? null : cost.getCostPrice();
		}
		catch (RuntimeException e) {
			log.warn("获取 SKU 最新成本失败，成本按空值降级，skuId={}, storeId={}", skuId, storeId, e);
			return null;
		}
	}

	/**
	 * 上报批次损耗 BI 宽表，任何跨域异常仅告警，不影响报损主流程。
	 */
	private void reportBatchWaste(TBatch batch, TWasteRecord record, WasteRecordSaveCmd cmd) {
		try {
			BatchWasteUpsertCmd biCmd = new BatchWasteUpsertCmd();
			biCmd.setStatDate(record.getOccurTime() != null ? record.getOccurTime().toLocalDate() : LocalDate.now());
			biCmd.setStoreId(cmd.getStoreId());
			biCmd.setBatchId(batch.getId());
			biCmd.setSkuId(cmd.getSkuId());
			biCmd.setSupplierId(batch.getSupplierId());
			biCmd.setInQty(batch.getInQty());
			biCmd.setSoldQty(batch.getSoldQty());
			biCmd.setWasteQty(cmd.getWasteQty());
			biCmd.setStockQty(batch.getAvailableQty());
			biCmd.setWasteAmount(record.getWasteAmount());
			biCmd.setRemainingDays(batch.getRemainingDays());
			remoteFinService.upsertBatchWaste(biCmd);
		}
		catch (RuntimeException e) {
			log.warn("上报批次损耗 BI 失败，wasteNo={}", record.getWasteNo(), e);
		}
	}

	private void writeLog(Long skuId, Long storeId, Long batchId, byte changeType, BigDecimal before,
			BigDecimal change, BigDecimal after, String refType, String refNo, Long operatorEmpId, String remark) {
		TInventoryLog log = new TInventoryLog();
		log.setSkuId(skuId);
		log.setStoreId(storeId);
		log.setChangeType(changeType);
		log.setBeforeQty(before);
		log.setChangeQty(change);
		log.setAfterQty(after);
		log.setRefType(refType);
		log.setRefNo(refNo);
		log.setOperatorEmpId(operatorEmpId);
		log.setRemark(remark);
		log.setCreateTime(LocalDateTime.now());
		inventoryLogRepository.save(log);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public com.fci.stk.api.BatchSummaryVO createBatchForReceipt(com.fci.stk.api.BatchCreateCmd cmd) {
		LocalDateTime now = LocalDateTime.now();
		TBatch batch = new TBatch();
		batch.setBatchNo(nextBatchNo(cmd));
		batch.setSkuId(cmd.getSkuId());
		batch.setStoreId(cmd.getStoreId());
		batch.setShelfPositionId(cmd.getShelfPositionId());
		batch.setReceiptId(cmd.getReceiptId());
		batch.setPoId(cmd.getPoId());
		batch.setSupplierId(cmd.getSupplierId());
		batch.setGrade(cmd.getGrade());
		batch.setInQty(cmd.getInQty());
		batch.setAvailableQty(cmd.getInQty());
		batch.setLockedQty(BigDecimal.ZERO);
		batch.setSoldQty(BigDecimal.ZERO);
		batch.setWasteQty(BigDecimal.ZERO);
		batch.setProductionDate(cmd.getProductionDate());
		batch.setExpireDate(cmd.getExpireDate());
		batch.setRemainingDays((int) ChronoUnit.DAYS.between(LocalDate.now(), cmd.getExpireDate()));
		batch.setNearExpiryFlag((byte) (batch.getRemainingDays() <= 3 ? 1 : 0));
		batch.setStatus((byte) 0);
		if (cmd.getCostPrice() != null) {
			batch.setCostPrice(cmd.getCostPrice());
		}
		batch.setCreateTime(now);
		batch.setUpdateTime(now);
		batch.setIsDeleted(0);
		batchRepository.save(batch);
		return toSummary(batch);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void stockInFromReceipt(com.fci.stk.api.StockAdjustCmd cmd) {
		LocalDateTime now = LocalDateTime.now();
		TBatch batch = cmd.getBatchId() == null ? null
				: batchRepository.findById(cmd.getBatchId())
					.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "批次不存在"));
		BigDecimal before = BigDecimal.ZERO;
		if (batch != null) {
			before = batch.getAvailableQty();
			batch.setAvailableQty(batch.getAvailableQty().add(cmd.getChangeQty()));
			batch.setInQty(batch.getInQty().add(cmd.getChangeQty()));
			batch.setUpdateTime(now);
			batchRepository.save(batch);
		}
		TInventory inventory = inventoryRepository.findBySkuIdAndStoreId(cmd.getSkuId(), cmd.getStoreId())
			.orElseGet(() -> {
				TInventory created = new TInventory();
				created.setSkuId(cmd.getSkuId());
				created.setStoreId(cmd.getStoreId());
				created.setWarehouseQty(BigDecimal.ZERO);
				created.setShelfQty(BigDecimal.ZERO);
				created.setFrozenQty(BigDecimal.ZERO);
				created.setAvailableQty(BigDecimal.ZERO);
				created.setInTransitQty(BigDecimal.ZERO);
				created.setSafetyQty(BigDecimal.ZERO);
				created.setWarnFlag((byte) 0);
				created.setVersion(0);
				created.setCreateTime(now);
				created.setUpdateTime(now);
				created.setIsDeleted(0);
				return created;
			});
		inventory.setWarehouseQty(inventory.getWarehouseQty().add(cmd.getChangeQty()));
		inventory.setShelfQty(inventory.getShelfQty().add(cmd.getChangeQty()));
		inventory.setUpdateTime(now);
		inventoryRepository.save(inventory);
		writeLog(cmd.getSkuId(), cmd.getStoreId(), cmd.getBatchId(), cmd.getChangeType() == null ? (byte) 1
				: cmd.getChangeType().byteValue(), before, cmd.getChangeQty(), before.add(cmd.getChangeQty()),
				cmd.getRefType(), cmd.getRefNo(), cmd.getOperatorEmpId(), cmd.getRemark());
	}

	private com.fci.stk.api.BatchSummaryVO toSummary(TBatch batch) {
		com.fci.stk.api.BatchSummaryVO vo = new com.fci.stk.api.BatchSummaryVO();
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

	private String nextBatchNo(com.fci.stk.api.BatchCreateCmd cmd) {
		// 批次号＝B + yyMMdd + SKU(3位) + 序号(4位)，共 14 位（≤18）
		String seq = String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
		return "B" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"))
				+ String.format("%03d", cmd.getSkuId() % 1000) + seq;
	}

	@Override
	public List<ReplenishFactor> buildReplenishFactors(Long storeId) {
		if (storeId == null) {
			throw new BizException(ErrorCode.COMMON_400, "门店ID不能为空");
		}
		List<TInventory> inventories = inventoryRepository.findByStoreId(storeId);
		if (inventories.isEmpty()) {
			return List.of();
		}
		// 近效期可售量：剩余效期 ≤ 3 天且在库/临期/折价中的批次可售量（即将不可售，计入缺口）
		Map<Long, BigDecimal> nearExpiryBySku = new HashMap<>();
		for (TBatch batch : batchRepository.findByStoreIdOrderByExpireDateAsc(storeId)) {
			byte st = batch.getStatus() == null ? BATCH_STATUS_IN_STOCK : batch.getStatus();
			boolean sellable = st == BATCH_STATUS_IN_STOCK || st == BATCH_STATUS_NEAR_EXPIRY
					|| st == BATCH_STATUS_DISCOUNTING;
			if (!sellable || batch.getRemainingDays() == null || batch.getRemainingDays() > REPLENISH_NEAR_EXPIRY_DAYS) {
				continue;
			}
			nearExpiryBySku.merge(batch.getSkuId(), nvl(batch.getAvailableQty()), BigDecimal::add);
		}
		// 近 7 日销量：扣减流水(type=2) 负向变动取绝对值累加
		Map<Long, BigDecimal> recentSalesBySku = new HashMap<>();
		LocalDateTime since = LocalDateTime.now().minusDays(REPLENISH_SALES_WINDOW_DAYS);
		for (TInventoryLog logEntry : inventoryLogRepository
			.findByStoreIdAndChangeTypeAndCreateTimeAfter(storeId, LOG_DEDUCT, since)) {
			recentSalesBySku.merge(logEntry.getSkuId(), nvl(logEntry.getChangeQty()).abs(), BigDecimal::add);
		}
		List<ReplenishFactor> factors = new ArrayList<>();
		for (TInventory inv : inventories) {
			BigDecimal available = nvl(inv.getShelfQty()).subtract(nvl(inv.getFrozenQty()));
			factors.add(new ReplenishFactor(inv.getSkuId(), available, nvl(inv.getSafetyQty()),
					nearExpiryBySku.getOrDefault(inv.getSkuId(), BigDecimal.ZERO),
					recentSalesBySku.getOrDefault(inv.getSkuId(), BigDecimal.ZERO)));
		}
		return factors;
	}

	private BigDecimal nvl(BigDecimal value) {
		return value == null ? BigDecimal.ZERO : value;
	}

}