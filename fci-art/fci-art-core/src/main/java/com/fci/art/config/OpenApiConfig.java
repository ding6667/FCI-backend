package com.fci.art.config;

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
 * 商品域 OpenAPI 文档配置（直连 http://localhost:9500/swagger-ui.html）。
 *
 * @author fci
 */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

	@Bean
	public OpenAPI artOpenAPI() {
		return new OpenAPI()
			.info(new Info()
				.title("fci-art 商品与定价域")
				.description("商品分类、品牌、SPU/SKU 档案、散称计量与皮重、售价会员价、价格方案、促销活动与陈列位接口（REQ-PROD-001~008）")
				.version("1.0.0"))
			.servers(List.of(new Server().url("/api/art").description("API 网关"),
					new Server().url("http://localhost:9500").description("服务直连")))
			.components(new Components().addSecuritySchemes("bearerAuth", new SecurityScheme()
				.type(SecurityScheme.Type.HTTP)
				.scheme("bearer")
				.bearerFormat("JWT")))
			.addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
	}

}
