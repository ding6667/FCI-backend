package com.fci.oms.repository;

import com.fci.oms.entity.TCompensation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CompensationRepository extends JpaRepository<TCompensation, Long> {

	Optional<TCompensation> findByCompNo(String compNo);

	List<TCompensation> findByTicketId(Long ticketId);

	Page<TCompensation> findByStatus(Byte status, Pageable pageable);

}
