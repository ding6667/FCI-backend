package com.fci.crm.api;

import com.fci.security.inner.FeignInnerInterceptor;
import com.fci.security.inner.InnerSignature;
import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;

/**
 * 会员域 Feign 客户端内部签名拦截器（注册到 Feign 子上下文）。
 *
 * <p>
 * Spring Cloud OpenFeign 仅从子上下文收集 {@code RequestInterceptor}（不查父上下文），
 * 故由消费方 {@code @FeignClient(configuration = CrmFeignInnerConfig.class)} 挂载，
 * 保证出站调用携带内部签名头。
 * </p>
 *
 * @author fci
 */
public class CrmFeignInnerConfig {

	@Bean
	public RequestInterceptor crmInnerSigningInterceptor(InnerSignature signature) {
		return new FeignInnerInterceptor(signature, "fci-crm");
	}

}