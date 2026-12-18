# FIN/CRM 结构对齐任务清单

feature: fin-crm-structure-alignment
根目录: 项目文件夹/fci-backend（Maven 聚合根 pom.xml）

## T1: fci-fin 拆分为 api/core 子模块

- **Objective**: 将单体 `fci-fin` 重组为 `packaging=pom` 的父工程 + `fci-fin-api` + `fci-fin-core`，对齐 fci-oms 结构。
- **Requirements**: R1
- **Write set**: `fci-fin/pom.xml`、`fci-fin/fci-fin-api/**`（pom + `src/main/java/com/fci/fin/api/RemoteFinService.java`、`src/main/java/com/fci/fin/dto/{BiDtos,CostDtos,InvoiceDtos,PaymentDtos,ReconDtos}.java`）、`fci-fin/fci-fin-core/**`（pom + 迁移自 `fci-fin/src` 的其余全部源码与 `src/main/resources/application.yml`）；迁移完成后删除 `fci-fin/src/`。整个 `fci-fin/` 目录由本任务独占。
- **Provides**: C-FIN-MODULE@1 (design.md §2.2)
- **Consumes**: -
- **Blocked by**: none
- **Deliverable**: `fci-fin` 成为聚合父工程（pom 含 modules api/core）；新建 `fci-fin-api`（承载 `com.fci.fin.api.RemoteFinService` 与全部 `com.fci.fin.dto.*`）与 `fci-fin-core`（承载 `com.fci.fin` 其余实现与 `application.yml`，并依赖 `fci-fin-api`）；包名 `com.fci.fin.*`、端口 9102、数据源与服务名保持不变。

## T2: fci-crm 拆分为 api/core 子模块

- **Objective**: 将单体 `fci-crm` 重组为 `packaging=pom` 的父工程 + `fci-crm-api` + `fci-crm-core`，对齐 fci-oms 结构。
- **Requirements**: R2
- **Write set**: `fci-crm/pom.xml`、`fci-crm/fci-crm-api/**`（pom + `src/main/java/com/fci/crm/api/RemoteCrmService.java`、`src/main/java/com/fci/crm/dto/{CouponDtos,MarketingDtos,MemberDtos}.java`）、`fci-crm/fci-crm-core/**`（pom + 迁移自 `fci-crm/src` 的其余全部源码与 `src/main/resources/application.yml`）；迁移完成后删除 `fci-crm/src/`。整个 `fci-crm/` 目录由本任务独占。
- **Provides**: C-CRM-MODULE@1 (design.md §2.2)
- **Consumes**: -
- **Blocked by**: none
- **Deliverable**: `fci-crm` 成为聚合父工程（pom 含 modules api/core）；新建 `fci-crm-api`（承载 `com.fci.crm.api.RemoteCrmService` 与全部 `com.fci.crm.dto.*`）与 `fci-crm-core`（承载 `com.fci.crm` 其余实现与 `application.yml`，并依赖 `fci-crm-api`）；包名 `com.fci.crm.*`、端口 9101、数据源与服务名保持不变。