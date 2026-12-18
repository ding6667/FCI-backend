package com.fci.oms.repository;

import com.fci.oms.entity.TAfterSaleTicket;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AfterSaleTicketRepository extends JpaRepository<TAfterSaleTicket, Long> {

	Optional<TAfterSaleTicket> findByTicketNo(String ticketNo);

	List<TAfterSaleTicket> findByOrderId(Long orderId);

	Page<TAfterSaleTicket> findByStoreIdAndStatus(Long storeId, Byte status, Pageable pageable);

	Page<TAfterSaleTicket> findByStoreId(Long storeId, Pageable pageable);

	Page<TAfterSaleTicket> findByStatus(Byte status, Pageable pageable);

	Page<TAfterSaleTicket> findByMemberId(Long memberId, Pageable pageable);

	List<TAfterSaleTicket> findByStatusAndDeadlineBefore(Byte status, java.time.Instant deadlineBefore);

	/**
	 * 按批次号查询影响面售后工单（批次召回）。
	 *
	 * <p>
	 * 售后工单表仅有 batch_id、无 batch_no，故先经 stk_batch.batch_no 解析出批次ID，
	 * 再按“工单责任批次直连”与“订单明细行所属批次→订单”两条路径合并取工单。
	 * </p>
	 */
	@Query(value = """
			SELECT t.*
			FROM oms_after_sale_ticket t
			WHERE t.is_deleted = 0
			  AND (
			    t.batch_id IN (SELECT b.id FROM stk_batch b WHERE b.batch_no = :batchNo AND b.is_deleted = 0)
			    OR t.order_id IN (
			      SELECT oi.order_id
			      FROM oms_order_item oi
			      JOIN stk_batch b2 ON b2.id = oi.batch_id
			      WHERE b2.batch_no = :batchNo AND oi.is_deleted = 0 AND b2.is_deleted = 0
			    )
			  )
			ORDER BY t.create_time DESC
			""", nativeQuery = true)
	List<TAfterSaleTicket> listByBatchNo(@Param("batchNo") String batchNo);

}
