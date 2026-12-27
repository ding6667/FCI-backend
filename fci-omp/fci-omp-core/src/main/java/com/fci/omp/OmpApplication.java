package com.fci.omp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 线上商城域服务启动类（端口 9400）。
 *
 * <p>
 * 只扫描本服务包；fci-common 与 fci-security 的组件通过各自的
 * {@code AutoConfiguration.imports} 装配。
 * </p>
 */
@SpringBootApplication(scanBasePackages = "com.fci.omp")
@EnableFeignClients(basePackages = { "com.fci.store.api", "com.fci.art.api", "com.fci.stk.api", "com.fci.crm.api",
		"com.fci.oms.api" })
public class OmpApplication {

	public static void main(String[] args) {
		SpringApplication.run(OmpApplication.class, args);
	}

}