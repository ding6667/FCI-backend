package com.fci.pur.repository;

import com.fci.pur.entity.TInquiry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface InquiryRepository extends JpaRepository<TInquiry, Long> {

	Optional<TInquiry> findByInquiryNo(String inquiryNo);

	Optional<TInquiry> findByIdempotencyKey(String idempotencyKey);

	Page<TInquiry> findByStatus(Byte status, Pageable pageable);

}