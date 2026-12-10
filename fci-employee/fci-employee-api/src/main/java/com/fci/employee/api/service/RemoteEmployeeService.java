package com.fci.employee.api.service;

import com.fci.employee.api.EmployeeFeignInnerConfig;
import com.fci.employee.api.dto.EmployeeBrief;
import com.fci.employee.api.dto.LoadUserResponse;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(contextId = "remoteEmployeeService", name = "fci-employee",
        path = "/inner/employee", url = "${fci.employee.base-url}",
        configuration = EmployeeFeignInnerConfig.class)
public interface RemoteEmployeeService {

    @GetMapping("/load-user")
    LoadUserResponse loadUser(@RequestParam("account") String account);

    @GetMapping("/brief")
    List<EmployeeBrief> briefs(@RequestParam("ids") List<Long> ids);
}