package com.fci.oms.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * 订单域 OpenAPI 文档配置（直连 http://localhost:9600/swagger-ui.html）。
 *
 * @author fci
 */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

	@Bean
	public OpenAPI omsOpenAPI() {
		return new OpenAPI()
			.info(new Info()
				.title("fci-oms 备货交付与售后域")
				.description("订单受理、支付流转、拣货称重补差、配送签收、自提核销、售后工单、退款与赔付接口（REQ-ORDER-005~014）")
				.version("1.0.0"))
			.servers(List.of(new Server().url("/api/oms").description("API 网关"),
					new Server().url("http://localhost:9600").description("服务直连")))
			.components(new Components().addSecuritySchemes("bearerAuth", new SecurityScheme()
				.type(SecurityScheme.Type.HTTP)
				.scheme("bearer")
				.bearerFormat("JWT")))
			.addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
	}

}
