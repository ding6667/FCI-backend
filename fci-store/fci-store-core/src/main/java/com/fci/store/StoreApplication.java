package com.fci.store;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 门店域服务启动类（端口 9300）。
 *
 * <p>
 * 只扫描本服务包；fci-common 与 fci-security 的组件通过各自的
 * {@code AutoConfiguration.imports} 装配。
 * </p>
 */
@SpringBootApplication(scanBasePackages = "com.fci.store")
@EnableFeignClients(basePackages = {"com.fci.employee.api", "com.fci.crm.api", "com.fci.oms.api",
        "com.fci.fin.api", "com.fci.store.remote"})
public class StoreApplication {

    public static void main(String[] args) {
        SpringApplication.run(StoreApplication.class, args);
    }

}