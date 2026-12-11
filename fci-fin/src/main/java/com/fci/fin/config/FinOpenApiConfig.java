package com.fci.fin.config;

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
 * 直连 Swagger（http://localhost:9102/swagger-ui.html）。
 *
 * @author fci-fin
 */
@Configuration
public class FinOpenApiConfig {

	@Bean
	public OpenAPI finOpenApi() {
		return new OpenAPI()
			.info(new Info().title("FCI FIN 账务与经营分析")
				.description("支付、发票、对账、商品成本与 BI 指标。内部接口 /inner/fin/** 需服务间签名。")
				.version("1.0.0"))
			.servers(List.of(new Server().url("/api/fin").description("API 网关")))
			.components(new Components().addSecuritySchemes("bearerAuth", new SecurityScheme()
				.type(SecurityScheme.Type.HTTP)
				.scheme("bearer")
				.bearerFormat("JWT")))
			.addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
	}

}
