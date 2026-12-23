fci-employee（员工/人事与账号权限域，M09）
负责人：丁宇轩

一、本模块对外提供的 Feign 接口
1. loadUser  GET /inner/employee/load-user  返回 ApiResult<RemoteUser>；消费方：fci-auth（登录按账号装载用户与权限）
2. briefs  GET /inner/employee/brief  返回 ApiResult<List<EmployeeBrief>>；消费方：fci-store（排班/收银员姓名回填）
3. checkApproved  GET /inner/employee/approval/check  返回 ApiResult<Boolean>；消费方：fci-art、fci-pur、fci-stk、fci-store、fci-oms（敏感操作审批通过性校验）
4. getApprovalByNo  GET /inner/employee/approval/by-no  返回 ApiResult<ApprovalBrief>；消费方：fci-art、fci-stk（按审批单号解析审批主键与结论）

二、其他模块为本模块提供的 Feign 接口
1. 来源 fci-store；接口类 RemoteStoreService；使用 brief(id)、briefs(ids)；用途：员工归属门店/管理门店名称回填

三、说明
- 对外接口类：com.fci.employee.api.service.RemoteEmployeeService（Feign 服务名 fci-employee）。
