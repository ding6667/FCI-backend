package com.fci.employee.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 员工域 MyBatis-Plus 配置：单数据源，审计字段由 {@link AuditMetaObjectHandler} 填充。
 */
@Configuration
public class MybatisPlusConfig {

	@Bean
	public MetaObjectHandler auditMetaObjectHandler() {
		return new AuditMetaObjectHandler();
	}

}