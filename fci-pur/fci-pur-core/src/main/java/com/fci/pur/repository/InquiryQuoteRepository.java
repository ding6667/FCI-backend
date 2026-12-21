package com.fci.pur.repository;

import com.fci.pur.entity.TInquiryQuote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InquiryQuoteRepository extends JpaRepository<TInquiryQuote, Long> {

	List<TInquiryQuote> findByInquiryId(Long inquiryId);

	Optional<TInquiryQuote> findByIdempotencyKey(String idempotencyKey);

	Optional<TInquiryQuote> findByInquiryIdAndSupplierId(Long inquiryId, Long supplierId);

}