package com.fci.art.repository;

import com.fci.art.entity.TProduct;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<TProduct, Long> {

	Optional<TProduct> findByProductCode(String productCode);

	Page<TProduct> findByCategoryId(Long categoryId, Pageable pageable);

	Page<TProduct> findByStatus(Byte status, Pageable pageable);

	Page<TProduct> findByProductNameContaining(String keyword, Pageable pageable);

	List<TProduct> findByCategoryId(Long categoryId);

	List<TProduct> findByStatusAndIsDeleted(Byte status, Byte isDeleted);

	List<TProduct> findByCategoryIdAndStatusAndIsDeleted(Long categoryId, Byte status, Byte isDeleted);

}
