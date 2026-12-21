package com.fci.stk.repository;

import com.fci.stk.entity.TColdChainRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ColdChainRecordRepository extends JpaRepository<TColdChainRecord, Long> {

	@Query("select r from TColdChainRecord r where r.isDeleted = 0 "
			+ "and (:storeId is null or r.storeId = :storeId) "
			+ "and (:deviceNo is null or r.deviceNo = :deviceNo) "
			+ "and (:batchId is null or r.batchId = :batchId) "
			+ "and (:start is null or r.collectedAt >= :start) "
			+ "and (:end is null or r.collectedAt <= :end) "
			+ "order by r.collectedAt desc")
	List<TColdChainRecord> query(@Param("storeId") Long storeId, @Param("deviceNo") String deviceNo,
			@Param("batchId") Long batchId, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

	@Query("select r from TColdChainRecord r where r.isDeleted = 0 and r.alertFlag = 1 "
			+ "and (:storeId is null or r.storeId = :storeId) "
			+ "and (:start is null or r.collectedAt >= :start) "
			+ "and (:end is null or r.collectedAt <= :end) "
			+ "order by r.collectedAt desc")
	List<TColdChainRecord> queryAlerts(@Param("storeId") Long storeId, @Param("start") LocalDateTime start,
			@Param("end") LocalDateTime end);

}