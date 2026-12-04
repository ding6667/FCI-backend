package com.fci.employee.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.io.Serializable;
import java.time.LocalDateTime;

@MappedSuperclass
@Getter
@Setter
public abstract class AuditEntity implements Serializable {

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private LocalDateTime createTime;

	@UpdateTimestamp
	@Column(nullable = false)
	private LocalDateTime updateTime;

	@Column(nullable = false)
	private Integer isDeleted = 0;

}