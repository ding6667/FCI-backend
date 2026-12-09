package com.fci.oms.repository;

import com.fci.oms.entity.TDeliveryOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DeliveryOrderRepository extends JpaRepository<TDeliveryOrder, Long> {

	Optional<TDeliveryOrder> findByDeliveryNo(String deliveryNo);

	List<TDeliveryOrder> findByOrderId(Long orderId);

	Page<TDeliveryOrder> findByStoreIdAndStatus(Long storeId, Byte status, Pageable pageable);

	Page<TDeliveryOrder> findByStoreId(Long storeId, Pageable pageable);

	Page<TDeliveryOrder> findByStatus(Byte status, Pageable pageable);

	Page<TDeliveryOrder> findByRiderEmpId(Long riderEmpId, Pageable pageable);

}
