package com.fci.omp.dto.cmd;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 平台档案保存入参。
 */
@Data
@Schema(description = "平台档案保存入参")
public class PlatformSaveCmd {

	@NotBlank(message = "平台编码不能为空")
	@Schema(description = "平台编码", defaultValue = "DOUYIN", example = "DOUYIN")
	private String platformCode;

	@NotBlank(message = "平台名称不能为空")
	@Schema(description = "平台名称：自营小程序/美团/饿了么/抖音", defaultValue = "抖音", example = "抖音")
	private String platformName;

	@Schema(description = "对接方式：OPEN_API/PUSH/PULL", defaultValue = "OPEN_API", example = "OPEN_API")
	private String apiType;

	@Schema(description = "应用ID（密钥不落库）", defaultValue = "app-douyin-001", example = "app-douyin-001")
	private String appId;

	@Schema(description = "平台佣金率", defaultValue = "0.1000", example = "0.1000")
	private BigDecimal commissionRate;

	@Schema(description = "是否自动接单：0-否 1-是", defaultValue = "0", example = "0")
	private Integer autoAccept;

	@Schema(description = "同步状态：0-中断 1-正常 2-降级", defaultValue = "1", example = "1")
	private Integer syncStatus;

	@Schema(description = "最近同步时间 yyyy-MM-dd HH:mm:ss", defaultValue = "2026-12-01 10:00:00",
			example = "2026-12-01 10:00:00")
	private LocalDateTime lastSyncTime;

	@Schema(description = "状态：0-停用 1-启用", defaultValue = "1", example = "1")
	private Integer status;

}