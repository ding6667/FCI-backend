package com.fci.pur.repository;

import com.fci.pur.entity.TReturnClaim;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReturnClaimRepository extends JpaRepository<TReturnClaim, Long> {

	Optional<TReturnClaim> findByReturnNo(String returnNo);

	Optional<TReturnClaim> findByIdempotencyKey(String idempotencyKey);

	Page<TReturnClaim> findByStatus(Byte status, Pageable pageable);

	Page<TReturnClaim> findBySupplierId(Long supplierId, Pageable pageable);

	List<TReturnClaim> findBySupplierIdAndStatusAndCreateTimeBetween(Long supplierId, Byte status,
			LocalDateTime start, LocalDateTime end);

}