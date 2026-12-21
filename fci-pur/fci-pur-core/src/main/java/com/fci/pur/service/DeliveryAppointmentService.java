package com.fci.pur.service;

import com.fci.common.api.PageResult;
import com.fci.pur.dto.cmd.DeliveryAppointmentCreateCmd;
import com.fci.pur.dto.vo.DeliveryAppointmentVO;

/**
 * 供应商到货预约服务（SCM-004）。
 *
 * @author fci
 */
public interface DeliveryAppointmentService {

	DeliveryAppointmentVO create(DeliveryAppointmentCreateCmd cmd, String idempotencyKey);

	/** 确认预约：0-待确认 → 1-已确认。 */
	DeliveryAppointmentVO confirm(String appointmentNo);

	/** 取消预约：0/1 → 3-已取消。 */
	DeliveryAppointmentVO cancel(String appointmentNo, String reason);

	DeliveryAppointmentVO getByNo(String appointmentNo);

	PageResult<DeliveryAppointmentVO> list(Byte status, Long supplierId, int page, int size);

}