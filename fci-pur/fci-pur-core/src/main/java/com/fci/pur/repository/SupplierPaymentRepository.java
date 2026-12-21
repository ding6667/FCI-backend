package com.fci.pur.repository;

import com.fci.pur.entity.TSupplierPayment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SupplierPaymentRepository extends JpaRepository<TSupplierPayment, Long> {

	List<TSupplierPayment> findByStatementId(Long statementId);

	Optional<TSupplierPayment> findByIdempotencyKey(String idempotencyKey);

}