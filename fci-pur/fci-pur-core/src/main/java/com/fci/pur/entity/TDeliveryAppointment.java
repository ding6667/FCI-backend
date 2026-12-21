package com.fci.pur.entity;

import com.fci.common.entity.AuditEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.time.LocalDate;

/**
 * 供应商到货预约（SCM-004）：到店时间窗、卸货库位与状态流转。
 *
 * @author fci
 */
@Getter
@Setter
@Entity
@Table(name = "pur_delivery_appointment")
public class TDeliveryAppointment extends AuditEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	private Long id;

	@Size(max = 32)
	@NotNull
	@Column(name = "appointment_no", nullable = false, length = 32)
	private String appointmentNo;

	@Column(name = "po_id")
	private Long poId;

	@NotNull
	@Column(name = "supplier_id", nullable = false)
	private Long supplierId;

	@NotNull
	@Column(name = "store_id", nullable = false)
	private Long storeId;

	@NotNull
	@Column(name = "arrive_date", nullable = false)
	private LocalDate arriveDate;

	@Size(max = 30)
	@NotNull
	@Column(name = "time_window", nullable = false, length = 30)
	private String timeWindow;

	@Size(max = 30)
	@Column(name = "location_code", length = 30)
	private String locationCode;

	@NotNull
	@ColumnDefault("0")
	@Column(name = "status", nullable = false)
	private Byte status;

	@Size(max = 255)
	@Column(name = "remark")
	private String remark;

	@Size(max = 64)
	@Column(name = "idempotency_key", length = 64)
	private String idempotencyKey;

}