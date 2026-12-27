package com.fci.oms.repository;

import com.fci.oms.entity.TOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<TOrder, Long> {

	Optional<TOrder> findByOrderNo(String orderNo);

	Optional<TOrder> findByIdempotencyKey(String idempotencyKey);

	Page<TOrder> findByMemberId(Long memberId, Pageable pageable);

	Page<TOrder> findByStoreId(Long storeId, Pageable pageable);

	Page<TOrder> findByStoreIdAndStatus(Long storeId, Byte status, Pageable pageable);

	Page<TOrder> findByStatus(Byte status, Pageable pageable);

	Page<TOrder> findByMemberIdAndStatusIn(Long memberId, java.util.Collection<Byte> statuses, Pageable pageable);

	List<TOrder> findByMemberIdAndStatusInOrderByCreateTimeDesc(Long memberId, java.util.Collection<Byte> statuses);

	List<TOrder> findByStatusAndExpirePayTimeBefore(Byte status, Instant expirePayTimeBefore);

	long countByMemberIdAndStatusIn(Long memberId, java.util.Collection<Byte> statuses);

	Optional<TOrder> findFirstByMemberIdAndStatusNotOrderByCreateTimeDesc(Long memberId, Byte status);

	List<TOrder> findByMemberIdAndStatusNotAndCreateTimeAfter(Long memberId, Byte status, Instant createTimeAfter);

	@Modifying
	@Query("update TOrder o set o.status = :toStatus, o.updateTime = :now where o.id = :orderId and o.status = :fromStatus")
	int casStatus(@Param("orderId") Long orderId, @Param("fromStatus") Byte fromStatus,
			@Param("toStatus") Byte toStatus, @Param("now") Instant now);

	@Modifying
	@Query("update TOrder o set o.status = :toStatus, o.payStatus = :payStatus, o.updateTime = :now "
			+ "where o.id = :orderId and o.status = :fromStatus")
	int casPay(@Param("orderId") Long orderId, @Param("fromStatus") Byte fromStatus,
			@Param("toStatus") Byte toStatus, @Param("payStatus") Byte payStatus, @Param("now") Instant now);

}
