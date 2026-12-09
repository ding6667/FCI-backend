package com.fci.art.repository;

import com.fci.art.entity.TPromotion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PromotionRepository extends JpaRepository<TPromotion, Long> {

	Optional<TPromotion> findByPromoNo(String promoNo);

	Page<TPromotion> findByStatus(Byte status, Pageable pageable);

}
