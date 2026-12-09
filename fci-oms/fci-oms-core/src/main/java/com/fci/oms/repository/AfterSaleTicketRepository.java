package com.fci.oms.repository;

import com.fci.oms.entity.TAfterSaleTicket;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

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

}
