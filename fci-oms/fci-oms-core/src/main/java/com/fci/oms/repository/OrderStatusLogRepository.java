package com.fci.oms.repository;

import com.fci.oms.entity.TOrderStatusLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderStatusLogRepository extends JpaRepository<TOrderStatusLog, Long> {

	List<TOrderStatusLog> findByOrderIdOrderByCreateTimeDesc(Long orderId);

}
