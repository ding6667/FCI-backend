# 1. Requirements

## 1.1 Requirement Areas

### R1: FIN 模块目录结构对齐
将 `fci-fin` 由「单体 Maven 模块（`fci-fin/pom.xml` packaging=jar + `src/`）」重组为「聚合父模块 + `fci-fin-api` + `fci-fin-core` 两个子模块」，与 `fci-oms`、`fci-employee` 等域模块的 api/core 结构一致。
- The system shall 将 `fci-fin` 目录改造为 `packaging=pom` 的父工程，并在其 `pom.xml` 中声明 `fci-fin-api`、`fci-fin-core` 两个 `<module>`。
- The system shall 将对外 Feign 契约接口 `com.fci.fin.api.RemoteFinService` 与全部 `com.fci.fin.dto.*` 数据模型放入 `fci-fin-api` 模块。
- The system shall 将其余实现（启动类、config、constant、controller、entity、mapper、remote、security、service、`application.yml`）放入 `fci-fin-core` 模块，并令 `fci-fin-core` 依赖 `fci-fin-api`。
- While 重组进行时, the system shall 保持所有 Java 包名（`com.fci.fin.*`）不变，对外可运行服务 `fci-fin`、接口路径、端口（9102）、数据源配置均不改变。

### R2: CRM 模块目录结构对齐
将 `fci-crm` 由单体 Maven 模块重组为「聚合父模块 + `fci-crm-api` + `fci-crm-core`」，规则与 R1 完全对称。
- The system shall 将 `fci-crm` 目录改造为 `packaging=pom` 的父工程并声明 `fci-crm-api`、`fci-crm-core` 两个 `<module>`。
- The system shall 将对外 Feign 契约接口 `com.fci.crm.api.RemoteCrmService` 与全部 `com.fci.crm.dto.*` 数据模型放入 `fci-crm-api` 模块。
- The system shall 将其余实现（启动类、config、constant、controller、entity、mapper、remote、security、service、`application.yml`）放入 `fci-crm-core` 模块，并令 `fci-crm-core` 依赖 `fci-crm-api`。
- While 重组进行时, the system shall 保持所有 Java 包名（`com.fci.crm.*`）不变，对外可运行服务 `fci-crm`、接口路径、端口（9101）、数据源配置均不改变。

# 2. Technical Design

## 2.1 Architecture and Implementation Boundaries

对齐基准为 `fci-oms` / `fci-employee` 的「父子模块 + api/core」结构：

```
fci-fin/
├── pom.xml                 # 聚合父工程 packaging=pom, modules=[fci-fin-api, fci-fin-core]
├── fci-fin-api/
│   ├── pom.xml             # artifactId=fci-fin-api, parent=fci-fin
│   └── src/main/java/com/fci/fin/api/RemoteFinService.java
│       src/main/java/com/fci/fin/dto/{BiDtos,CostDtos,InvoiceDtos,PaymentDtos,ReconDtos}.java
└── fci-fin-core/
    ├── pom.xml             # artifactId=fci-fin-core, parent=fci-fin, 依赖 fci-fin-api
    └── src/main/java/com/fci/fin/{FinApplication, config, constant, controller, entity, mapper, remote, security, service}
        src/main/resources/application.yml
```

`fci-crm` 同构：

```
fci-crm/
├── pom.xml                 # packaging=pom, modules=[fci-crm-api, fci-crm-core]
├── fci-crm-api/
│   ├── pom.xml
│   └── src/main/java/com/fci/crm/api/RemoteCrmService.java
│       src/main/java/com/fci/crm/dto/{CouponDtos,MarketingDtos,MemberDtos}.java
└── fci-crm-core/
    ├── pom.xml
    └── src/main/java/com/fci/crm/{CrmApplication, config, constant, controller, entity, mapper, remote, security, service}
        src/main/resources/application.yml
```

关键边界决策（全部唯一确定，不留二选一）：

1. **api 模块职责**：只承载「对外 Feign 契约接口 + DTO 数据模型」。DTO 已被核对为纯净 POJO（仅依赖 `io.swagger.v3.oas.annotations.media.Schema`、`lombok`、`jakarta.validation.constraints.*`、`java.*`），不引用任何 entity/mapper/service，可整体上移。
2. **DTO 归属**：fin 的 5 个 DTO 文件、crm 的 3 个 DTO 文件**全部**放入各自 api 模块，且保留原包名 `com.fci.fin.dto` / `com.fci.crm.dto`。core 依赖 api 后仍以原 import 访问，core 内代码无需改包名。
3. **契约接口位置**：`RemoteFinService` / `RemoteCrmService` 由原 `src/.../api/` 迁入 api 模块同名包 `com.fci.fin.api` / `com.fci.crm.api`。
4. **consumer 客户端留 core**：`remote/`（`RemoteOrderService`、`RemoteApprovalService`、`remote/dto/*`）是 fin/crm 调外部域的 Feign 客户端，属实现，留 core。
5. **父子 pom 风格对齐 `fci-oms`**：父 pom `packaging=pom` 且声明 `<modules>`；根 `pom.xml` 现有 `<module>fci-crm</module>`、`<module>fci-fin</module>` 保持不变即可（聚合会递归子模块）。**不修改** `fci-bom`（与 oms/pur/stk/art 一致，core→api 依赖在 core pom 内以 `${project.version}` 显式声明）。
6. **包名与运行配置不变**：`scanBasePackages`、`@MapperScan`、`springdoc.packages-to-scan` 仍为 `com.fci.fin` / `com.fci.crm`，`application.yml` 原样迁入 core，端口/库/服务名不变。
7. **不引入新功能**：不新增 Feign 内部签名配置、不启用 `@EnableFeignClients`、不改变任何接口语义。仅做结构重组。

Out of scope：数据访问层技术（fin/crm 维持 MyBatis-Plus）、业务逻辑、DDL、接口契约内容、其他模块。

## 2.2 Interface Contracts

### C-FIN-MODULE@1: fci-fin api/core 模块边界

- Provider / Consumers: `fci-fin-api`（provider）/ `fci-fin-core`（consumer）；Requirements: R1
- Public surface（精确坐标与文件集合）:
  - 父 pom `fci-fin/pom.xml`：`<artifactId>fci-fin</artifactId>`、`<packaging>pom</packaging>`、`<parent>` 指向 `com.fci:fci-backend:1.0.0`、`<modules>` 依次为 `fci-fin-api`、`fci-fin-core`；属性 `maven.compiler.source/target=17`、`project.build.sourceEncoding=UTF-8`；无 `<dependencies>`。
  - `fci-fin-api/pom.xml`：`<parent>`=`com.fci:fci-fin:1.0.0`、`<artifactId>fci-fin-api</artifactId>`；依赖：`com.fci:fci-common`、`com.fci:fci-security`、`org.springdoc:springdoc-openapi-starter-webmvc-ui`、`org.springframework.boot:spring-boot-starter-validation`、`org.springframework.cloud:spring-cloud-starter-openfeign`、`org.springframework:spring-web`、`org.projectlombok:lombok`(scope=provided)。
  - `fci-fin-core/pom.xml`：`<parent>`=`com.fci:fci-fin:1.0.0`、`<artifactId>fci-fin-core</artifactId>`；依赖：`com.fci:fci-fin-api`(version=`${project.version}`) + 迁移自原 `fci-fin/pom.xml` 的全部依赖（fci-common、fci-security、spring-boot-starter-web/validation/security/data-redis/actuator、springdoc 2.6.0、swagger-annotations-jakarta 2.2.22 provided、mybatis-plus-spring-boot3-starter 3.5.7、mysql-connector-j runtime、nacos-discovery、nacos-config、openfeign、hutool-all 5.8.48、lombok provided）；`<build>` 保留 `finalName=fci-fin` 与 `spring-boot-maven-plugin` 的 `repackage` execution。
  - `fci-fin-api` 源码集合（包名不变）：`com/fci/fin/api/RemoteFinService.java`；`com/fci/fin/dto/BiDtos.java`、`CostDtos.java`、`InvoiceDtos.java`、`PaymentDtos.java`、`ReconDtos.java`。
  - `fci-fin-core` 源码集合：`com/fci/fin/FinApplication.java` 及 `config/`、`constant/`、`controller/`、`entity/`、`mapper/`、`remote/`、`security/`、`service/` 全部文件；`src/main/resources/application.yml`。原 `fci-fin/src` 目录迁移完成后删除。
- Ownership: provider 写出文件 = `fci-fin/pom.xml`、`fci-fin/fci-fin-api/**`；consumer 写出文件 = `fci-fin/fci-fin-core/**`。
- Failure semantics: `fci-fin-core` 必须以编译期依赖获得 `fci-fin-api`；`RemoteFinService` 引用的 `com.fci.fin.dto.*` 与 core 内所有 `com.fci.fin.dto.*` 引用必须解析到 api 模块；若遗漏依赖或误将 DTO 留在 core，将导致「找不到符号 com.fci.fin.dto / com.fci.fin.api」编译失败。
- Interaction semantics / status: core → api 单向编译依赖，无运行时调用、无事务、无锁变化。**READY**。

### C-CRM-MODULE@1: fci-crm api/core 模块边界

- Provider / Consumers: `fci-crm-api`（provider）/ `fci-crm-core`（consumer）；Requirements: R2
- Public surface（精确坐标与文件集合）:
  - 父 pom `fci-crm/pom.xml`：`<artifactId>fci-crm</artifactId>`、`<packaging>pom</packaging>`、`<parent>`=`com.fci:fci-backend:1.0.0`、`<modules>` 依次为 `fci-crm-api`、`fci-crm-core`；属性同 C-FIN-MODULE@1；无 `<dependencies>`。
  - `fci-crm-api/pom.xml`：`<parent>`=`com.fci:fci-crm:1.0.0`、`<artifactId>fci-crm-api</artifactId>`；依赖集合与 `fci-fin-api` 相同（fci-common、fci-security、springdoc-openapi-starter-webmvc-ui、spring-boot-starter-validation、spring-cloud-starter-openfeign、spring-web、lombok provided）。
  - `fci-crm-core/pom.xml`：`<parent>`=`com.fci:fci-crm:1.0.0`、`<artifactId>fci-crm-core</artifactId>`；依赖：`com.fci:fci-crm-api`(version=`${project.version}`) + 迁移自原 `fci-crm/pom.xml` 的全部依赖（同 fin-core 依赖集合）；`<build>` 保留 `finalName=fci-crm` 与 `spring-boot-maven-plugin` 的 `repackage`。
  - `fci-crm-api` 源码集合（包名不变）：`com/fci/crm/api/RemoteCrmService.java`；`com/fci/crm/dto/CouponDtos.java`、`MarketingDtos.java`、`MemberDtos.java`。
  - `fci-crm-core` 源码集合：`com/fci/crm/CrmApplication.java` 及 `config/`、`constant/`、`controller/`、`entity/`、`mapper/`、`remote/`、`security/`、`service/` 全部文件；`src/main/resources/application.yml`。原 `fci-crm/src` 迁移完成后删除。
- Ownership: provider 写出文件 = `fci-crm/pom.xml`、`fci-crm/fci-crm-api/**`；consumer 写出文件 = `fci-crm/fci-crm-core/**`。
- Failure semantics: 同 C-FIN-MODULE@1（core 必须依赖 api；全部 `com.fci.crm.dto.*` 与 `com.fci.crm.api.*` 需解析到 api 模块）。
- Interaction semantics / status: core → api 单向编译依赖，无运行时时序。**READY**。

## 2.3 Service Interaction Matrix & Open Decisions

本次为纯 Maven 模块结构重组，**无跨服务运行时调用**。唯一跨模块关系为构建期编译依赖：

| Caller | Callee | Method | Transaction boundary | Lock order | Idempotency |
| ------ | ------ | ------ | -------------------- | ---------- | ----------- |
| fci-fin-core | fci-fin-api | 编译期类解析（import `com.fci.fin.api`/`com.fci.fin.dto`） | 无（构建期） | 无 | 无（幂等：静态构建） |
| fci-crm-core | fci-crm-api | 编译期类解析（import `com.fci.crm.api`/`com.fci.crm.dto`） | 无（构建期） | 无 | 无（幂等：静态构建） |

开放决策：无。DTO 归属、父子 pom 风格、bom 处理已在 §2.1 全部收敛为唯一方案。