package com.fci.crm.config;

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
 * 直连 Swagger（http://localhost:9101/swagger-ui.html）。
 *
 * <p>
 * 网关透传的身份头做成 apiKey 安全方案：调试时点 Authorize 填 X-User-Id / X-Perms 即可，
 * 与 employee 域「只注解、挂网关」的做法相比，本模块额外提供独立文档入口。
 * </p>
 *
 * @author fci-crm
 */
@Configuration
public class CrmOpenApiConfig {

	@Bean
	public OpenAPI crmOpenApi() {
		return new OpenAPI()
			.info(new Info().title("FCI CRM 会员经营与促销")
				.description("会员档案、等级积分、优惠券与触达。内部接口 /inner/crm/** 需服务间签名。")
				.version("1.0.0"))
			.servers(List.of(new Server().url("/api/crm").description("API 网关")))
			.components(new Components().addSecuritySchemes("bearerAuth", new SecurityScheme()
				.type(SecurityScheme.Type.HTTP)
				.scheme("bearer")
				.bearerFormat("JWT")))
			.addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
	}

}
