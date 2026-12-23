# fci-security（内部调用安全公共库）

负责人：丁宇轩

## 一、本模块对外提供的 Feign 接口

无。

## 二、其他模块为本模块提供的 Feign 接口

无。

## 三、说明

- 提供 FeignInnerInterceptor（出站内部签名）与 InnerAuthFilter（入站签名校验）等安全组件，被各业务模块以 JAR 依赖方式引用（非 Feign 服务接口）。
