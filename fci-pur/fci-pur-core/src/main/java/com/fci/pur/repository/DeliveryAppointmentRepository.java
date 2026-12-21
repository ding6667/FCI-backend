package com.fci.pur.repository;

import com.fci.pur.entity.TDeliveryAppointment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DeliveryAppointmentRepository extends JpaRepository<TDeliveryAppointment, Long> {

	Optional<TDeliveryAppointment> findByAppointmentNo(String appointmentNo);

	Optional<TDeliveryAppointment> findByIdempotencyKey(String idempotencyKey);

	Page<TDeliveryAppointment> findByStatus(Byte status, Pageable pageable);

	Page<TDeliveryAppointment> findBySupplierId(Long supplierId, Pageable pageable);

}