package com.fci.stk.repository;

import com.fci.stk.entity.TBatchFreeze;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BatchFreezeRepository extends JpaRepository<TBatchFreeze, Long> {

	List<TBatchFreeze> findByRecallIdOrderByIdAsc(Long recallId);

	List<TBatchFreeze> findByBatchIdAndFreezeStatus(Long batchId, Integer freezeStatus);

}