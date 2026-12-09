package com.fci.oms.repository;

import com.fci.oms.entity.TRefundRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RefundRecordRepository extends JpaRepository<TRefundRecord, Long> {

	Optional<TRefundRecord> findByRefundNo(String refundNo);

	Optional<TRefundRecord> findByIdempotentKey(String idempotentKey);

	List<TRefundRecord> findByOrderId(Long orderId);

	Page<TRefundRecord> findByRefundStatus(Byte refundStatus, Pageable pageable);

}
