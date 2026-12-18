package com.fci.stk.repository;

import com.fci.stk.entity.TTradeEventConsume;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TradeEventConsumeRepository extends JpaRepository<TTradeEventConsume, Long> {

    Optional<TTradeEventConsume> findByEventIdAndConsumer(String eventId, String consumer);
}