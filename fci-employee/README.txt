模块：fci-employee（员工/人事与账号权限域，SYS）
负责人：丁宇轩

一、本模块对外提供的 Feign 接口
接口类：com.fci.employee.api.service.RemoteEmployeeService（Feign 服务名：fci-employee）
提供给以下模块调用：fci-auth（登录取用户）、fci-store（排班/收银取员工姓名）；fci-oms 的 core 亦依赖该 api（当前未启用 Feign 调用）
方法：
1. loadUser(account)   GET  /inner/employee/load-user   返回 ApiResult<RemoteUser>（按账号取登录用户及其权限）
2. briefs(ids)         GET  /inner/employee/brief       返回 ApiResult<List<EmployeeBrief>>（按员工ID批量取简要）

二、其他模块为本模块提供的 Feign 接口
来源模块：fci-store
接口类：com.fci.store.api.service.RemoteStoreService（Feign 服务名：fci-store）
启用方式：本模块 @EnableFeignClients(basePackages = "com.fci.store.api")
用途：取门店信息，用于员工归属门店/管理门店的名称回填（EmployeeServiceImpl、EmployeeProfileServiceImpl 调用 brief/briefs）