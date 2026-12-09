package com.fci.oms.repository;

import com.fci.oms.entity.TOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderItemRepository extends JpaRepository<TOrderItem, Long> {

	List<TOrderItem> findByOrderId(Long orderId);

	List<TOrderItem> findBySkuId(Long skuId);

}
