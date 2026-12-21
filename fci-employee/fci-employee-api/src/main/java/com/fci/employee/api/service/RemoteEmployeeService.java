package com.fci.employee.api.service;

import com.fci.common.api.ApiResult;
import com.fci.employee.api.EmployeeFeignInnerConfig;
import com.fci.employee.api.dto.ApprovalBrief;
import com.fci.employee.api.dto.EmployeeBrief;
import com.fci.employee.api.dto.RemoteUser;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(contextId = "remoteEmployeeService", name = "fci-employee",
        url = "${fci.employee.base-url:http://localhost:9100}",
        configuration = EmployeeFeignInnerConfig.class)
public interface RemoteEmployeeService {

    @GetMapping("/inner/employee/load-user")
    ApiResult<RemoteUser> loadUser(@RequestParam("account") String account);

    @GetMapping("/inner/employee/brief")
    ApiResult<List<EmployeeBrief>> briefs(@RequestParam("ids") List<Long> ids);

    @GetMapping("/inner/employee/approval/check")
    ApiResult<Boolean> checkApproved(@RequestParam("approvalNo") String approvalNo);

    /**
     * 按审批单号查询审批记录摘要（含主键 id 与结论 approveResult），供业务域解析审批主键并校验通过。
     */
    @GetMapping("/inner/employee/approval/by-no")
    ApiResult<ApprovalBrief> getApprovalByNo(@RequestParam("approvalNo") String approvalNo);

}