package com.fci.auth.feign;

import com.fci.auth.dto.LoadUserResponse;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * url 模式，免注册中心也能跑；内部签名头由 fci-security 的 Feign 拦截器统一附加。
 */
@FeignClient(name = "fci-employee", url = "${fci.employee.base-url}")
public interface RemoteEmployeeService {

    @GetMapping("/inner/employee/load-user")
    LoadUserResponse loadUser(@RequestParam("account") String account);
}