package com.fci.art.repository;

import com.fci.art.entity.TPricePlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface PricePlanRepository extends JpaRepository<TPricePlan, Long> {

	List<TPricePlan> findBySkuId(Long skuId);

	List<TPricePlan> findByBatchId(Long batchId);

	/**
	 * 按 SKU×门店在生效窗口内取用（BR-04/05 优先级小者先，store_id=0 为全店兜底）。
	 */
	List<TPricePlan> findBySkuIdAndStoreIdInAndEffectStartLessThanEqualAndEffectEndGreaterThanEqual(Long skuId,
			List<Long> storeIds, Instant start, Instant end);

}
