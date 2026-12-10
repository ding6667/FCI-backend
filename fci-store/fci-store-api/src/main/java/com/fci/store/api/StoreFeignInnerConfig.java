package com.fci.store.api;

import com.fci.security.inner.FeignInnerInterceptor;
import com.fci.security.inner.InnerSignature;
import org.springframework.context.annotation.Bean;

/**
 * 门店域 Feign 客户端内部签名配置：注册内部签名拦截器到 Feign 子上下文。
 *
 * <p>
 * Spring Cloud OpenFeign 仅从子上下文收集 {@code RequestInterceptor}（不查父上下文），
 * 故通过 {@code @FeignClient(configuration = StoreFeignInnerConfig.class)} 挂载，
 * 保证 EMPLOYEE/OMP→STORE 等出站内部调用携带内部签名头（X-Inner-*）。
 * </p>
 *
 * @author fci
 */
public class StoreFeignInnerConfig {

    @Bean
    public FeignInnerInterceptor storeInnerSigningInterceptor(InnerSignature signature) {
        return new FeignInnerInterceptor(signature, "fci-store");
    }

}