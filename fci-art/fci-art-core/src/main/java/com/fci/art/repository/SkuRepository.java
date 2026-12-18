package com.fci.art.repository;

import com.fci.art.entity.TSku;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SkuRepository extends JpaRepository<TSku, Long> {

	Optional<TSku> findBySkuCode(String skuCode);

	Optional<TSku> findByBarcode(String barcode);

	List<TSku> findByProductId(Long productId);

	List<TSku> findByProductIdIn(List<Long> productIds);

	Page<TSku> findByProductIdIn(List<Long> productIds, Pageable pageable);

	Page<TSku> findByProductIdInAndStatusAndOnlineFlagAndIsDeleted(List<Long> productIds, Byte status,
			Byte onlineFlag, Byte isDeleted, Pageable pageable);

	long countByProductId(Long productId);

}
