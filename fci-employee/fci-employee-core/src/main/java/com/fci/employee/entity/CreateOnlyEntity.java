package com.fci.employee.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.io.Serializable;
import java.time.LocalDateTime;

@MappedSuperclass
@Getter
@Setter
public abstract class CreateOnlyEntity implements Serializable {

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private LocalDateTime createTime;

}