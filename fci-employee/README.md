# fci-employee（员工/人事与账号权限域，M09）

负责人：丁宇轩

## 一、本模块对外提供的 Feign 接口

| 方法 | HTTP 路径 | 返回 | 消费方与用途 |
|---|---|---|---|
| loadUser | GET /inner/employee/load-user | ApiResult<RemoteUser> | fci-auth（登录按账号装载用户与权限） |
| briefs | GET /inner/employee/brief | ApiResult<List<EmployeeBrief>> | fci-store（排班/收银员姓名回填） |
| checkApproved | GET /inner/employee/approval/check | ApiResult<Boolean> | fci-art、fci-pur、fci-stk、fci-store、fci-oms（敏感操作审批通过性校验） |
| getApprovalByNo | GET /inner/employee/approval/by-no | ApiResult<ApprovalBrief> | fci-art、fci-stk（按审批单号解析审批主键与结论） |

Feign 服务名：`fci-employee`；默认端口：9100。

## 二、其他模块为本模块提供的 Feign 接口

| 来源模块 | 接口类 | 使用的方法 | 本模块用途 |
|---|---|---|---|
| fci-store | RemoteStoreService | brief(id)、briefs(ids) | 员工归属门店/管理门店名称回填 |

## 三、说明

- 对外接口类：com.fci.employee.api.service.RemoteEmployeeService（Feign 服务名 fci-employee）。
