package com.fci.oms.repository;

import com.fci.oms.entity.TradeOutbox;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface TradeOutboxRepository extends JpaRepository<TradeOutbox, Long> {

	boolean existsByEventId(String eventId);

	List<TradeOutbox> findTop100ByStatusOrderByIdAsc(Integer status);

	List<TradeOutbox> findTop100ByStatusAndNextRetryTimeBeforeOrderByIdAsc(Integer status, Instant time);

}