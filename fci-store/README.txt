模块：fci-store（门店域）
负责人：丁宇轩

一、本模块对外提供的 Feign 接口
接口类：com.fci.store.api.service.RemoteStoreService（Feign 服务名：fci-store）
提供给以下模块调用：fci-employee、fci-omp、fci-oms、fci-pur、fci-stk
方法：
1. brief(id)           GET  /inner/store/brief      返回 StoreBrief（按门店ID取门店简要）
2. briefs(ids)         GET  /inner/store/briefs     返回 List<StoreBrief>（批量取门店简要）
3. delivery(storeId)   GET  /inner/store/delivery   返回 StoreDelivery（取门店配送信息）

二、其他模块为本模块提供的 Feign 接口
来源模块：fci-employee
接口类：com.fci.employee.api.service.RemoteEmployeeService（Feign 服务名：fci-employee）
启用方式：本模块 @EnableFeignClients(basePackages = "com.fci.employee.api")
用途：取员工信息（ShiftServiceImpl 排班/收银员姓名回填，调用 briefs）