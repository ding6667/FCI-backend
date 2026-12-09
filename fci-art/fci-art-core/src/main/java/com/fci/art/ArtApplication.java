package com.fci.art;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 商品与定价域服务启动类（端口 9500）。
 *
 * <p>
 * 实体位于本模块 {@code com.fci.art.entity}，默认扫描即覆盖；fci-common 的过滤器/异常处理器
 * 与 fci-security 的内部签名组件通过各自的 {@code AutoConfiguration.imports} 装配。
 * </p>
 */
@SpringBootApplication(scanBasePackages = "com.fci.art")
@EnableFeignClients(basePackages = "com.fci")
public class ArtApplication {

	public static void main(String[] args) {
		SpringApplication.run(ArtApplication.class, args);
	}

}
