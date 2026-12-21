package com.fci.stk.repository;

import com.fci.stk.entity.TRecall;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RecallRepository extends JpaRepository<TRecall, Long> {

	Optional<TRecall> findByRecallNo(String recallNo);

	List<TRecall> findByStoreIdAndStatusOrderByIdDesc(Long storeId, Integer status);

	List<TRecall> findByStoreIdOrderByIdDesc(Long storeId);

	List<TRecall> findAllByOrderByIdDesc();

}