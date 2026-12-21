package com.fci.pur.repository;

import com.fci.pur.entity.TSupplierStatement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface SupplierStatementRepository extends JpaRepository<TSupplierStatement, Long> {

	Optional<TSupplierStatement> findByStatementNo(String statementNo);

	Optional<TSupplierStatement> findBySupplierIdAndPeriodStartAndPeriodEnd(Long supplierId, LocalDate periodStart,
			LocalDate periodEnd);

	Page<TSupplierStatement> findByStatus(Byte status, Pageable pageable);

	Page<TSupplierStatement> findBySupplierId(Long supplierId, Pageable pageable);

}