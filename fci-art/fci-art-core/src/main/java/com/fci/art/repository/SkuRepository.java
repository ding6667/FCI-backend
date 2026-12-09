package com.fci.art.repository;

import com.fci.art.entity.TSku;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SkuRepository extends JpaRepository<TSku, Long> {

	Optional<TSku> findBySkuCode(String skuCode);

	Optional<TSku> findByBarcode(String barcode);

	List<TSku> findByProductId(Long productId);

	List<TSku> findByProductIdIn(List<Long> productIds);

	long countByProductId(Long productId);

}
