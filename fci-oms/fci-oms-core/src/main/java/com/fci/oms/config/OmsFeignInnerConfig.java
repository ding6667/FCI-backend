package com.fci.oms.config;

import com.fci.security.inner.FeignInnerInterceptor;
import com.fci.security.inner.InnerSignature;
import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 订单域 Feign 客户端内部签名拦截器（注册到 Feign 子上下文）。
 *
 * @author fci
 */
@Configuration(proxyBeanMethods = false)
public class OmsFeignInnerConfig {

	@Bean
	public RequestInterceptor omsInnerSigningInterceptor(InnerSignature signature) {
		return new FeignInnerInterceptor(signature, "fci-oms");
	}

}
