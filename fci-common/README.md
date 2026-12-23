# fci-common（公共组件库）

负责人：丁宇轩

## 一、本模块对外提供的 Feign 接口

无。

## 二、其他模块为本模块提供的 Feign 接口

无。

## 三、说明

- 提供 ApiResult/PageResult、BizException/ErrorCode、审计基类等公共类，被各业务模块以 JAR 依赖方式引用（非 Feign）。
