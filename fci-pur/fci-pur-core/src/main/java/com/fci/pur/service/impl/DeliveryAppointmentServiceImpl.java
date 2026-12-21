package com.fci.pur.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.pur.dto.cmd.DeliveryAppointmentCreateCmd;
import com.fci.pur.dto.vo.DeliveryAppointmentVO;
import com.fci.pur.entity.TDeliveryAppointment;
import com.fci.pur.repository.DeliveryAppointmentRepository;
import com.fci.pur.service.DeliveryAppointmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 供应商到货预约实现（SCM-004）：状态机 0-待确认 →1-已确认 →2-已到店，或 →3-已取消。
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class DeliveryAppointmentServiceImpl implements DeliveryAppointmentService {

	private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

	private static final byte ST_PENDING = 0;

	private static final byte ST_CONFIRMED = 1;

	private static final byte ST_CANCELLED = 3;

	private final DeliveryAppointmentRepository appointmentRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public DeliveryAppointmentVO create(DeliveryAppointmentCreateCmd cmd, String idempotencyKey) {
		if (StrUtil.isNotBlank(idempotencyKey)) {
			TDeliveryAppointment existing = appointmentRepository.findByIdempotencyKey(idempotencyKey).orElse(null);
			if (existing != null) {
				return toVO(existing);
			}
		}
		TDeliveryAppointment appointment = new TDeliveryAppointment();
		appointment.setAppointmentNo(nextNo());
		appointment.setPoId(cmd.getPoId());
		appointment.setSupplierId(cmd.getSupplierId());
		appointment.setStoreId(cmd.getStoreId());
		appointment.setArriveDate(cmd.getArriveDate());
		appointment.setTimeWindow(cmd.getTimeWindow());
		appointment.setLocationCode(cmd.getLocationCode());
		appointment.setStatus(ST_PENDING);
		appointment.setRemark(cmd.getRemark());
		appointment.setIdempotencyKey(idempotencyKey);
		appointmentRepository.save(appointment);
		return toVO(appointment);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public DeliveryAppointmentVO confirm(String appointmentNo) {
		TDeliveryAppointment appointment = getEntity(appointmentNo);
		if (appointment.getStatus() == null || appointment.getStatus() != ST_PENDING) {
			throw new BizException(ErrorCode.COMMON_409, "仅待确认的预约可确认，当前状态：" + appointment.getStatus());
		}
		appointment.setStatus(ST_CONFIRMED);
		appointmentRepository.save(appointment);
		return toVO(appointment);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public DeliveryAppointmentVO cancel(String appointmentNo, String reason) {
		TDeliveryAppointment appointment = getEntity(appointmentNo);
		if (appointment.getStatus() == null
				|| (appointment.getStatus() != ST_PENDING && appointment.getStatus() != ST_CONFIRMED)) {
			throw new BizException(ErrorCode.COMMON_409, "当前状态不允许取消：" + appointment.getStatus());
		}
		appointment.setStatus(ST_CANCELLED);
		if (StrUtil.isNotBlank(reason)) {
			appointment.setRemark(reason);
		}
		appointmentRepository.save(appointment);
		return toVO(appointment);
	}

	@Override
	public DeliveryAppointmentVO getByNo(String appointmentNo) {
		return toVO(getEntity(appointmentNo));
	}

	@Override
	public PageResult<DeliveryAppointmentVO> list(Byte status, Long supplierId, int page, int size) {
		PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.max(size, 1),
				Sort.by(Sort.Direction.DESC, "createTime"));
		Page<TDeliveryAppointment> data;
		if (supplierId != null) {
			data = appointmentRepository.findBySupplierId(supplierId, pageRequest);
		}
		else if (status != null) {
			data = appointmentRepository.findByStatus(status, pageRequest);
		}
		else {
			data = appointmentRepository.findAll(pageRequest);
		}
		Page<DeliveryAppointmentVO> mapped = data.map(this::toVO);
		return PageResult.of(mapped.getContent(), mapped.getTotalElements(), mapped.getNumber() + 1, mapped.getSize());
	}

	private TDeliveryAppointment getEntity(String appointmentNo) {
		return appointmentRepository.findByAppointmentNo(appointmentNo)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "到货预约不存在：" + appointmentNo));
	}

	private String nextNo() {
		return "DA" + LocalDate.now().format(NO_FMT)
				+ String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
	}

	private DeliveryAppointmentVO toVO(TDeliveryAppointment appointment) {
		DeliveryAppointmentVO vo = new DeliveryAppointmentVO();
		vo.setId(appointment.getId());
		vo.setAppointmentNo(appointment.getAppointmentNo());
		vo.setPoId(appointment.getPoId());
		vo.setSupplierId(appointment.getSupplierId());
		vo.setStoreId(appointment.getStoreId());
		vo.setArriveDate(appointment.getArriveDate());
		vo.setTimeWindow(appointment.getTimeWindow());
		vo.setLocationCode(appointment.getLocationCode());
		vo.setStatus(appointment.getStatus());
		vo.setRemark(appointment.getRemark());
		vo.setCreateTime(appointment.getCreateTime());
		return vo;
	}

}