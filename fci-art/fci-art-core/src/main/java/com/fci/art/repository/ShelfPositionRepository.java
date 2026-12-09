package com.fci.art.repository;

import com.fci.art.entity.TShelfPosition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ShelfPositionRepository extends JpaRepository<TShelfPosition, Long> {

	Optional<TShelfPosition> findByPositionCode(String positionCode);

	List<TShelfPosition> findByStoreId(Long storeId);

	List<TShelfPosition> findByStoreIdAndStatus(Long storeId, Byte status);

	List<TShelfPosition> findBySkuId(Long skuId);

}
