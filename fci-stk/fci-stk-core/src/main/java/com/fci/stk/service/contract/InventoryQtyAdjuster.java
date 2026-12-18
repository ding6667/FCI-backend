package com.fci.stk.service.contract;

import com.fci.stk.entity.TInventory;
import com.fci.stk.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 库存汇总（stk_inventory）增量调整器：按 skuId＋门店定位行，按字段增量调整，
 * 并在末尾统一重算 available_qty＝shelf_qty − frozen_qty，保持汇总口径自洽。
 *
 * <p>
 * 与批次操作同口径：在同一本地事务内读改写，按 skuId＋storeId 定位；行不存在时默认安全跳过
 * （{@code createIfAbsent=false}），仅入库、盘盈回补等「首次建档」场景显式允许创建。
 * 业务幂等由调用方的锁定状态（lock.status）与单据状态机保证，重复消费不会二次扣减。
 * </p>
 *
 * @author fci
 */
@Component
@RequiredArgsConstructor
public class InventoryQtyAdjuster {

	private final InventoryRepository inventoryRepository;

	/**
	 * 增量调整库存汇总行。
	 * @param shelfDelta 在架量增量（可为负）
	 * @param frozenDelta 冻结量增量（可为负）
	 * @param inTransitDelta 在途量增量（可为负）
	 * @param createIfAbsent 行不存在时是否创建零值行
	 * @return 调整后的库存汇总行；行不存在且不允许创建时返回 null
	 */
	public TInventory adjust(Long skuId, Long storeId, BigDecimal shelfDelta, BigDecimal frozenDelta,
			BigDecimal inTransitDelta, boolean createIfAbsent) {
		if (skuId == null || storeId == null) {
			return null;
		}
		TInventory inventory = inventoryRepository.findBySkuIdAndStoreId(skuId, storeId).orElse(null);
		if (inventory == null) {
			if (!createIfAbsent) {
				return null;
			}
			inventory = newEntity(skuId, storeId);
		}
		inventory.setShelfQty(nvl(inventory.getShelfQty()).add(nvl(shelfDelta)));
		inventory.setFrozenQty(nvl(inventory.getFrozenQty()).add(nvl(frozenDelta)));
		inventory.setInTransitQty(nvl(inventory.getInTransitQty()).add(nvl(inTransitDelta)));
		inventory.setAvailableQty(inventory.getShelfQty().subtract(inventory.getFrozenQty()));
		inventory.setUpdateTime(LocalDateTime.now());
		inventoryRepository.save(inventory);
		return inventory;
	}

	private TInventory newEntity(Long skuId, Long storeId) {
		TInventory inventory = new TInventory();
		inventory.setSkuId(skuId);
		inventory.setStoreId(storeId);
		inventory.setWarehouseQty(BigDecimal.ZERO);
		inventory.setShelfQty(BigDecimal.ZERO);
		inventory.setFrozenQty(BigDecimal.ZERO);
		inventory.setAvailableQty(BigDecimal.ZERO);
		inventory.setInTransitQty(BigDecimal.ZERO);
		inventory.setSafetyQty(BigDecimal.ZERO);
		inventory.setWarnFlag((byte) 0);
		inventory.setVersion(0);
		inventory.setIsDeleted(0);
		return inventory;
	}

	private static BigDecimal nvl(BigDecimal value) {
		return value == null ? BigDecimal.ZERO : value;
	}

}