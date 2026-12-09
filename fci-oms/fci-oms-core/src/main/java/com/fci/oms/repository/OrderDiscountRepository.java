package com.fci.oms.repository;

import com.fci.oms.entity.TOrderDiscount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderDiscountRepository extends JpaRepository<TOrderDiscount, Long> {

	List<TOrderDiscount> findByOrderId(Long orderId);

}
