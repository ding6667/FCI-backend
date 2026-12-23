# fci-auth（登录鉴权与会话服务）

负责人：丁宇轩

## 一、本模块对外提供的 Feign 接口

无。

## 二、其他模块为本模块提供的 Feign 接口

| 来源模块 | 接口类 | 使用的方法 | 本模块用途 |
|---|---|---|---|
| fci-employee | RemoteEmployeeService | loadUser(account) | 登录时按账号装载身份、状态、角色与权限快照 |

## 三、说明

- 本模块不对外提供业务 Feign 接口；登录/刷新/注销以 REST 提供。
