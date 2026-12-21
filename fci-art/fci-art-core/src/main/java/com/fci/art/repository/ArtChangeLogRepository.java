package com.fci.art.repository;

import com.fci.art.entity.TArtChangeLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface ArtChangeLogRepository extends JpaRepository<TArtChangeLog, Long> {

	@Query("select c from TArtChangeLog c where c.isDeleted = 0 "
			+ "and (:bizType is null or c.bizType = :bizType) "
			+ "and (:bizId is null or c.bizId = :bizId) "
			+ "and (:refSkuId is null or c.refSkuId = :refSkuId) "
			+ "and (:operatorEmpId is null or c.operatorEmpId = :operatorEmpId) "
			+ "and (:startTime is null or c.changeTime >= :startTime) "
			+ "and (:endTime is null or c.changeTime <= :endTime) "
			+ "order by c.changeTime desc, c.id desc")
	Page<TArtChangeLog> query(@Param("bizType") String bizType, @Param("bizId") Long bizId,
			@Param("refSkuId") Long refSkuId, @Param("operatorEmpId") Long operatorEmpId,
			@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime,
			Pageable pageable);

}