package com.fci.oms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 备货交付与售后域服务启动类（端口 9600）。
 *
 * <p>
 * 实体位于本模块 {@code com.fci.oms.entity}；支付超时关单（BR-16）由定时任务扫描驱动。
 * </p>
 */
@SpringBootApplication(scanBasePackages = "com.fci.oms")
@EnableFeignClients(basePackages = { "com.fci.oms.api", "com.fci.art.api", "com.fci.stk.api", "com.fci.crm.api",
		"com.fci.fin.api", "com.fci.store.api", "com.fci.omp.api", "com.fci.employee.api" })
@EnableScheduling
public class OmsApplication {

	public static void main(String[] args) {
		SpringApplication.run(OmsApplication.class, args);
	}

}
