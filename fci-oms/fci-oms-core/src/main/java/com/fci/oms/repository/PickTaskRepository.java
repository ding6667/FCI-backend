package com.fci.oms.repository;

import com.fci.oms.entity.TPickTask;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PickTaskRepository extends JpaRepository<TPickTask, Long> {

	Optional<TPickTask> findByTaskNo(String taskNo);

	List<TPickTask> findByOrderId(Long orderId);

	Page<TPickTask> findByStoreIdAndStatus(Long storeId, Byte status, Pageable pageable);

	Page<TPickTask> findByStoreId(Long storeId, Pageable pageable);

	Page<TPickTask> findByStatus(Byte status, Pageable pageable);

	List<TPickTask> findByStatus(Byte status);

}
