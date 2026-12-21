package com.fci.oms.repository;

import com.fci.oms.entity.TOrderSubstitute;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderSubstituteRepository extends JpaRepository<TOrderSubstitute, Long> {

	Optional<TOrderSubstitute> findBySubNo(String subNo);

	Optional<TOrderSubstitute> findByOrderItemId(Long orderItemId);

	List<TOrderSubstitute> findByTaskNo(String taskNo);

	List<TOrderSubstitute> findByOrderId(Long orderId);

}