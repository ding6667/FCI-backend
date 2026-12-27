package com.fci.omp.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 顾客端商品展示图等本地静态资源映射：{@code /m/res/**} → {@code <fci.omp.resource-dir>/**}
 * （默认后端根目录 {@code fci-backend/resource/}，目录内按 {@code products/<skuId>.jpg} 存放商品主图）。
 *
 * <p>经网关转发后对外地址为 {@code /api/omp/m/res/products/<skuId>.jpg}；该前缀已在网关白名单放行，
 * 浏览器 {@code <img>} 标签可直接加载，无需携带令牌。</p>
 */
@Slf4j
@Configuration
public class OmpResourceConfig implements WebMvcConfigurer {

	@Value("${fci.omp.resource-dir:resource}")
	private String resourceDir;

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		Path dir = Paths.get(resourceDir).toAbsolutePath().normalize();
		if (!Files.exists(dir)) {
			log.warn("OMP 静态资源目录不存在：{}（商品展示图将无法加载，前端会回退 iconKey SVG）", dir);
		}
		String location = dir.toUri().toString();
		if (!location.endsWith("/")) {
			location = location + "/";
		}
		log.info("OMP 静态资源映射 /m/res/** -> {}", location);
		registry.addResourceHandler("/m/res/**")
			.addResourceLocations(location)
			.setCachePeriod(60 * 60 * 24 * 7);
	}

}