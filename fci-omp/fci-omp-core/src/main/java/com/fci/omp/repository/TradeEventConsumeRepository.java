package com.fci.omp.repository;

import com.fci.omp.entity.TradeEventConsume;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TradeEventConsumeRepository extends JpaRepository<TradeEventConsume, Long> {

    Optional<TradeEventConsume> findByEventIdAndConsumer(String eventId, String consumer);
}