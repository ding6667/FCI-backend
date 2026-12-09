package com.fci.art.config;

import com.fci.security.inner.FeignInnerInterceptor;
import com.fci.security.inner.InnerSignature;
import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 商品域 Feign 客户端内部签名拦截器（注册到 Feign 子上下文）。
 *
 * @author fci
 */
@Configuration(proxyBeanMethods = false)
public class ArtFeignInnerConfig {

	@Bean
	public RequestInterceptor artInnerSigningInterceptor(InnerSignature signature) {
		return new FeignInnerInterceptor(signature, "fci-art");
	}

}
