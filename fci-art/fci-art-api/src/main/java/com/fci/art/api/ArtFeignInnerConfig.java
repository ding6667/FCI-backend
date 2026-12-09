package com.fci.art.api;

import com.fci.security.inner.FeignInnerInterceptor;
import com.fci.security.inner.InnerSignature;
import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;

/**
 * 商品域 Feign 客户端内部签名拦截器（注册到 Feign 子上下文）。
 *
 * <p>
 * Spring Cloud OpenFeign 仅从子上下文收集 {@code RequestInterceptor}（不查父上下文），
 * 故由消费方 {@code @FeignClient(configuration = ArtFeignInnerConfig.class)} 挂载。
 * </p>
 *
 * @author fci
 */
public class ArtFeignInnerConfig {

	@Bean
	public RequestInterceptor artInnerSigningInterceptor(InnerSignature signature) {
		return new FeignInnerInterceptor(signature, "fci-art");
	}

}
