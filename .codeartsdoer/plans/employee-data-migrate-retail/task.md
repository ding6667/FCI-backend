# 员工域数据迁移到 fci_retail 与权限节点重建

## T1: 员工全量数据迁移与权限节点重建 seed

- **Objective**: 把 fci_employee 14 表数据全量覆盖进 fci_retail 的 employee_* 表，并按真实功能节点重建覆盖全模块的权限与角色授权，同步三份 seed 脚本。
- **Requirements**: R1, R2, R3, R4, R5, R7
- **Write set**:
  - `项目文件夹/fci-backend/fci-employee/docs/seed/employee_seed.sql`
  - `项目文件夹/fci-backend/docs/sql/fci_retail_seed.sql`
  - `项目文件夹/fci-backend/fci-store/docs/seed/store_seed.sql`
- **Provides**: C-DATA@1, C-PERM@1, C-PERM@2, C-ROLEGRANT@1, C-ROLEGRANT@2, C-FK@1, C-SEED@1 (design.md §2.2)
- **Consumes**: 无
- **Blocked by**: none
- **Deliverable**: 三个 seed 文件包含 14 张 employee_* 表的全量 REPLACE/DELETE+INSERT 语句（员工 18/角色 11/员工角色 19/审批 18/考勤 40/打卡 14/证照 14/假期余额 54/请假 6/审计 55/班次 9/排班 50）、47 个菜单节点 + 54 个员工域接口节点 + 6 个按钮节点 + C-PERM@2 的全模块接口节点（art/pur/stk/oms/omp），以及 11 个角色的授权关系；含 store_store 的 S003 行与 manager_emp_id 修正。

## T2: employee 与 auth 模块 Swagger 默认值对齐

- **Objective**: 核对并修正 employee/auth 模块所有默认参数与路径参数示例，使其指向迁移后的真实数据。
- **Requirements**: R6
- **Write set**:
  - `项目文件夹/fci-backend/fci-employee/fci-employee-core/src/main/java/com/fci/employee/controller/ApprovalController.java`
  - `项目文件夹/fci-backend/fci-employee/fci-employee-core/src/main/java/com/fci/employee/controller/AttendanceController.java`
  - `项目文件夹/fci-backend/fci-employee/fci-employee-core/src/main/java/com/fci/employee/controller/AuthQueryController.java`
  - `项目文件夹/fci-backend/fci-employee/fci-employee-core/src/main/java/com/fci/employee/controller/CertificateController.java`
  - `项目文件夹/fci-backend/fci-employee/fci-employee-core/src/main/java/com/fci/employee/controller/EmployeeController.java`
  - `项目文件夹/fci-backend/fci-employee/fci-employee-core/src/main/java/com/fci/employee/controller/EmployeeProfileController.java`
  - `项目文件夹/fci-backend/fci-employee/fci-employee-core/src/main/java/com/fci/employee/controller/InnerEmployeeController.java`
  - `项目文件夹/fci-backend/fci-employee/fci-employee-core/src/main/java/com/fci/employee/controller/LeaveController.java`
  - `项目文件夹/fci-backend/fci-employee/fci-employee-core/src/main/java/com/fci/employee/controller/OperationLogController.java`
  - `项目文件夹/fci-backend/fci-employee/fci-employee-core/src/main/java/com/fci/employee/controller/PermissionController.java`
  - `项目文件夹/fci-backend/fci-employee/fci-employee-core/src/main/java/com/fci/employee/controller/RoleController.java`
  - `项目文件夹/fci-backend/fci-employee/fci-employee-core/src/main/java/com/fci/employee/controller/ScheduleController.java`
  - `项目文件夹/fci-backend/fci-employee/fci-employee-core/src/main/java/com/fci/employee/controller/ShiftController.java`
  - `项目文件夹/fci-backend/fci-employee/fci-employee-core/src/main/java/com/fci/employee/dto/query/EmployeeQuery.java`
  - `项目文件夹/fci-backend/fci-auth/src/main/java/com/fci/auth/dto/cmd/LoginCmd.java`
  - `项目文件夹/fci-backend/fci-auth/src/main/java/com/fci/auth/dto/cmd/RefreshCmd.java`
- **Provides**: 无
- **Consumes**: C-SWAGGER@1, C-PERM@1 (design.md §2.2)
- **Blocked by**: none
- **Deliverable**: employee/auth 模块每个默认参数与路径示例在 C-SWAGGER@1 口径内可解析；不再存在指向不存在员工/门店/班次/角色的默认值（若原值已可解析则文件保持原样）。

## T3: 其余八个模块 Swagger 默认值对齐

- **Objective**: 核对并修正 art/crm/fin/omp/oms/pur/stk/store 所有默认参数，使其在迁移后的 fci_retail 中可解析。
- **Requirements**: R6
- **Write set**:
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/controller/BrandController.java`
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/controller/CategoryController.java`
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/controller/InnerArtController.java`
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/controller/PricePlanController.java`
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/controller/ProductController.java`
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/controller/PromotionController.java`
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/controller/ShelfPositionController.java`
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/controller/SkuController.java`
  - `项目文件夹/fci-backend/fci-crm/src/main/java/com/fci/crm/controller/CouponController.java`
  - `项目文件夹/fci-backend/fci-crm/src/main/java/com/fci/crm/controller/InnerCrmController.java`
  - `项目文件夹/fci-backend/fci-crm/src/main/java/com/fci/crm/controller/MarketingController.java`
  - `项目文件夹/fci-backend/fci-crm/src/main/java/com/fci/crm/controller/MemberController.java`
  - `项目文件夹/fci-backend/fci-fin/src/main/java/com/fci/fin/controller/BiController.java`
  - `项目文件夹/fci-backend/fci-fin/src/main/java/com/fci/fin/controller/CostController.java`
  - `项目文件夹/fci-backend/fci-fin/src/main/java/com/fci/fin/controller/InnerFinController.java`
  - `项目文件夹/fci-backend/fci-fin/src/main/java/com/fci/fin/controller/InvoiceController.java`
  - `项目文件夹/fci-backend/fci-fin/src/main/java/com/fci/fin/controller/PaymentController.java`
  - `项目文件夹/fci-backend/fci-fin/src/main/java/com/fci/fin/controller/ReconciliationController.java`
  - `项目文件夹/fci-backend/fci-omp/fci-omp-core/src/main/java/com/fci/omp/controller/ChannelAllocController.java`
  - `项目文件夹/fci-backend/fci-omp/fci-omp-core/src/main/java/com/fci/omp/controller/ChannelSyncController.java`
  - `项目文件夹/fci-backend/fci-omp/fci-omp-core/src/main/java/com/fci/omp/controller/DeliveryAreaController.java`
  - `项目文件夹/fci-backend/fci-omp/fci-omp-core/src/main/java/com/fci/omp/controller/InnerOmpController.java`
  - `项目文件夹/fci-backend/fci-omp/fci-omp-core/src/main/java/com/fci/omp/controller/PlatformController.java`
  - `项目文件夹/fci-backend/fci-omp/fci-omp-core/src/main/java/com/fci/omp/controller/PlatformSkuMappingController.java`
  - `项目文件夹/fci-backend/fci-omp/fci-omp-core/src/main/java/com/fci/omp/controller/ReviewController.java`
  - `项目文件夹/fci-backend/fci-oms/fci-oms-core/src/main/java/com/fci/oms/controller/AfterSaleController.java`
  - `项目文件夹/fci-backend/fci-oms/fci-oms-core/src/main/java/com/fci/oms/controller/DeliveryController.java`
  - `项目文件夹/fci-backend/fci-oms/fci-oms-core/src/main/java/com/fci/oms/controller/InnerOrderController.java`
  - `项目文件夹/fci-backend/fci-oms/fci-oms-core/src/main/java/com/fci/oms/controller/OrderController.java`
  - `项目文件夹/fci-backend/fci-oms/fci-oms-core/src/main/java/com/fci/oms/controller/PickTaskController.java`
  - `项目文件夹/fci-backend/fci-pur/fci-pur-core/src/main/java/com/fci/pur/controller/GoodsReceiptController.java`
  - `项目文件夹/fci-backend/fci-pur/fci-pur-core/src/main/java/com/fci/pur/controller/InnerPurchaseController.java`
  - `项目文件夹/fci-backend/fci-pur/fci-pur-core/src/main/java/com/fci/pur/controller/PurchaseOrderController.java`
  - `项目文件夹/fci-backend/fci-pur/fci-pur-core/src/main/java/com/fci/pur/controller/SupplierController.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/controller/InnerStkController.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/controller/InventoryLockController.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/controller/InventoryLogController.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/controller/StockContractController.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/controller/StocktakeController.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/controller/TransferOrderController.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/controller/WasteRecordController.java`
  - `项目文件夹/fci-backend/fci-store/fci-store-core/src/main/java/com/fci/store/controller/InnerStoreController.java`
  - `项目文件夹/fci-backend/fci-store/fci-store-core/src/main/java/com/fci/store/controller/SettlementController.java`
  - `项目文件夹/fci-backend/fci-store/fci-store-core/src/main/java/com/fci/store/controller/ShiftController.java`
  - `项目文件夹/fci-backend/fci-store/fci-store-core/src/main/java/com/fci/store/controller/StoreLicenseController.java`
- **Provides**: 无
- **Consumes**: C-SWAGGER@1 (design.md §2.2)
- **Blocked by**: none
- **Deliverable**: 八个模块的默认参数均指向 C-SWAGGER@1 列出的真实键；仅对悬空默认值做最小替换，其余文件保持原样。

## T4: 执行导入并逐一核查关联与默认值

- **Objective**: 在 fci_retail 执行 seed 导入，逐表核查行数、权限节点、角色授权、跨表引用与 Swagger 默认值，并实测 employee 服务。
- **Requirements**: R1, R2, R3, R4, R5, R6
- **Write set**: -
- **Provides**: 无
- **Consumes**: C-DATA@1, C-PERM@1, C-ROLEGRANT@1, C-FK@1, C-SEED@1, C-SWAGGER@1 (design.md §2.2)
- **Blocked by**: T1 (evidence: 需要 T1 产出的 employee_seed.sql/store_seed.sql 才能导入数据), T2 (evidence: 需要 T2 的默认值结论才能判定 employee/auth 实测通过), T3 (evidence: 需要 T3 的默认值结论才能判定其余模块实测通过), T5, T6, T7, T8, T9, T10, T11, T12 (evidence: 需各模块鉴权注解落地后才能实测 403/200 与接口可用性)
- **Deliverable**: 一份核查结果，列出 14 表实际行数、permission 三类节点数量（47/54/6）、role_permission 总数与 ADMIN 覆盖率、43 个员工引用列的悬空明细（应为空）、每个模块默认参数的解析结果，以及 employee 服务 `/v3/api-docs` 与至少一条业务接口（员工分页/详情/角色列表）的实际返回。
## T5: art 模块接口鉴权

- **Objective**: 给 art 模块所有对外接口补 `@PreAuthorize` 操作控制点。
- **Requirements**: R7
- **Write set**:
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/controller/BrandController.java`
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/controller/CategoryController.java`
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/controller/PricePlanController.java`
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/controller/ProductController.java`
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/controller/PromotionController.java`
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/controller/ShelfPositionController.java`
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/controller/SkuController.java`
- **Provides**: 无
- **Consumes**: C-PERM@2, C-AUTHZ@1 (design.md §2.2)
- **Blocked by**: none
- **Deliverable**: art 7 个 controller 的每个对外方法带 `@PreAuthorize("hasAuthority('<art:资源:动作>')")`，`InnerArtController`（/inner/art）保持无注解。

## T6: pur 模块接口鉴权

- **Objective**: 给 pur 模块所有对外接口补 `@PreAuthorize`。
- **Requirements**: R7
- **Write set**:
  - `项目文件夹/fci-backend/fci-pur/fci-pur-core/src/main/java/com/fci/pur/controller/SupplierController.java`
  - `项目文件夹/fci-backend/fci-pur/fci-pur-core/src/main/java/com/fci/pur/controller/PurchaseOrderController.java`
  - `项目文件夹/fci-backend/fci-pur/fci-pur-core/src/main/java/com/fci/pur/controller/GoodsReceiptController.java`
- **Provides**: 无
- **Consumes**: C-PERM@2, C-AUTHZ@1 (design.md §2.2)
- **Blocked by**: none
- **Deliverable**: pur 3 个 controller 每个对外方法带 `pur:supplier|po|receipt:(view|manage)` 注解，`InnerPurchaseController` 保持无注解。

## T7: stk 模块接口鉴权

- **Objective**: 给 stk 模块所有对外接口补 `@PreAuthorize`。
- **Requirements**: R7
- **Write set**:
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/controller/BatchController.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/controller/InventoryController.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/controller/InventoryLockController.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/controller/InventoryLogController.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/controller/StockContractController.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/controller/StocktakeController.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/controller/TransferOrderController.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/controller/WasteRecordController.java`
- **Provides**: 无
- **Consumes**: C-PERM@2, C-AUTHZ@1 (design.md §2.2)
- **Blocked by**: none
- **Deliverable**: stk 8 个 controller 对外方法按资源带 `stk:inventory|batch|stocktake|transfer|waste:(view|manage)` 注解，`InnerStkController` 保持无注解。

## T8: oms 模块接口鉴权

- **Objective**: 给 oms 模块所有对外接口补 `@PreAuthorize`。
- **Requirements**: R7
- **Write set**:
  - `项目文件夹/fci-backend/fci-oms/fci-oms-core/src/main/java/com/fci/oms/controller/OrderController.java`
  - `项目文件夹/fci-backend/fci-oms/fci-oms-core/src/main/java/com/fci/oms/controller/AfterSaleController.java`
  - `项目文件夹/fci-backend/fci-oms/fci-oms-core/src/main/java/com/fci/oms/controller/DeliveryController.java`
  - `项目文件夹/fci-backend/fci-oms/fci-oms-core/src/main/java/com/fci/oms/controller/PickTaskController.java`
- **Provides**: 无
- **Consumes**: C-PERM@2, C-AUTHZ@1 (design.md §2.2)
- **Blocked by**: none
- **Deliverable**: oms 4 个 controller 对外方法带 `oms:order|after-sale|delivery|pick:(view|manage)` 注解，`InnerOrderController` 保持无注解。

## T9: omp 模块接口鉴权

- **Objective**: 给 omp 模块除已鉴权 controller 外的对外接口补 `@PreAuthorize`。
- **Requirements**: R7
- **Write set**:
  - `项目文件夹/fci-backend/fci-omp/fci-omp-core/src/main/java/com/fci/omp/controller/ChannelSyncController.java`
  - `项目文件夹/fci-backend/fci-omp/fci-omp-core/src/main/java/com/fci/omp/controller/DeliveryAreaController.java`
  - `项目文件夹/fci-backend/fci-omp/fci-omp-core/src/main/java/com/fci/omp/controller/PlatformController.java`
  - `项目文件夹/fci-backend/fci-omp/fci-omp-core/src/main/java/com/fci/omp/controller/PlatformSkuMappingController.java`
  - `项目文件夹/fci-backend/fci-omp/fci-omp-core/src/main/java/com/fci/omp/controller/ReviewController.java`
- **Provides**: 无
- **Consumes**: C-PERM@2, C-AUTHZ@1 (design.md §2.2)
- **Blocked by**: none
- **Deliverable**: 5 个 controller 对外方法分别带 `omp:channel:sync`、`omp:delivery-area`、`omp:platform`、`omp:mapping`、`omp:review` 注解，`ChannelAllocController` 保持 `omp:alloc`，`InnerOmpController` 保持无注解。

## T10: store 模块遗留接口鉴权补齐

- **Objective**: 补齐 store 模块中尚未加 `@PreAuthorize` 的对外接口。
- **Requirements**: R7
- **Write set**:
  - `项目文件夹/fci-backend/fci-store/fci-store-core/src/main/java/com/fci/store/controller/CounterController.java`
  - `项目文件夹/fci-backend/fci-store/fci-store-core/src/main/java/com/fci/store/controller/CounterShiftController.java`
  - `项目文件夹/fci-backend/fci-store/fci-store-core/src/main/java/com/fci/store/controller/DailySettlementController.java`
  - `项目文件夹/fci-backend/fci-store/fci-store-core/src/main/java/com/fci/store/controller/FoodSafetyLedgerController.java`
  - `项目文件夹/fci-backend/fci-store/fci-store-core/src/main/java/com/fci/store/controller/ReservationController.java`
  - `项目文件夹/fci-backend/fci-store/fci-store-core/src/main/java/com/fci/store/controller/SettlementController.java`
  - `项目文件夹/fci-backend/fci-store/fci-store-core/src/main/java/com/fci/store/controller/ShiftController.java`
  - `项目文件夹/fci-backend/fci-store/fci-store-core/src/main/java/com/fci/store/controller/ShiftHandoverController.java`
  - `项目文件夹/fci-backend/fci-store/fci-store-core/src/main/java/com/fci/store/controller/StoreActionController.java`
  - `项目文件夹/fci-backend/fci-store/fci-store-core/src/main/java/com/fci/store/controller/StoreAdminController.java`
  - `项目文件夹/fci-backend/fci-store/fci-store-core/src/main/java/com/fci/store/controller/StoreLicenseController.java`
  - `项目文件夹/fci-backend/fci-store/fci-store-core/src/main/java/com/fci/store/controller/WeighingRecordController.java`
- **Provides**: 无
- **Consumes**: C-PERM@2, C-AUTHZ@1 (design.md §2.2)
- **Blocked by**: none
- **Deliverable**: store 12 个 controller 的每个对外方法都有对应 `store:*` 注解（无遗漏），`InnerStoreController` 保持无注解。

## T11: employee 模块遗留接口鉴权补齐

- **Objective**: 补齐 employee 模块尚未加 `@PreAuthorize` 的对外接口（保留内部与自身接口豁免）。
- **Requirements**: R7
- **Write set**:
  - `项目文件夹/fci-backend/fci-employee/fci-employee-core/src/main/java/com/fci/employee/controller/ApprovalController.java`
  - `项目文件夹/fci-backend/fci-employee/fci-employee-core/src/main/java/com/fci/employee/controller/EmployeeController.java`
  - `项目文件夹/fci-backend/fci-employee/fci-employee-core/src/main/java/com/fci/employee/controller/AttendanceController.java`
  - `项目文件夹/fci-backend/fci-employee/fci-employee-core/src/main/java/com/fci/employee/controller/AuthQueryController.java`
- **Provides**: 无
- **Consumes**: C-PERM@1, C-AUTHZ@1 (design.md §2.2)
- **Blocked by**: none
- **Deliverable**: `GET /approvals:check`→`approval:list`、`PUT /employees/{empId}/status`→`employee:edit`、`GET /attendance/mine`→`hr:attendance` 已加注解；`POST /approvals`、`/auth/me`、`/employees/{empId}:permissions` 保持无注解。

## T12: crm 与 fin 模块遗留接口鉴权补齐

- **Objective**: 核对并补齐 crm/fin 模块对外接口中尚未鉴权的部分（内部与回调豁免）。
- **Requirements**: R7
- **Write set**:
  - `项目文件夹/fci-backend/fci-crm/src/main/java/com/fci/crm/controller/CouponController.java`
  - `项目文件夹/fci-backend/fci-crm/src/main/java/com/fci/crm/controller/MarketingController.java`
  - `项目文件夹/fci-backend/fci-crm/src/main/java/com/fci/crm/controller/MemberController.java`
  - `项目文件夹/fci-backend/fci-fin/src/main/java/com/fci/fin/controller/BiController.java`
  - `项目文件夹/fci-backend/fci-fin/src/main/java/com/fci/fin/controller/CostController.java`
  - `项目文件夹/fci-backend/fci-fin/src/main/java/com/fci/fin/controller/InvoiceController.java`
  - `项目文件夹/fci-backend/fci-fin/src/main/java/com/fci/fin/controller/PaymentController.java`
  - `项目文件夹/fci-backend/fci-fin/src/main/java/com/fci/fin/controller/ReconciliationController.java`
- **Provides**: 无
- **Consumes**: C-PERM@1, C-AUTHZ@1 (design.md §2.2)
- **Blocked by**: none
- **Deliverable**: crm/fin 对外接口全部已有或补齐 `coupon/member/marketing/fin:*` 注解，`InnerCrmController`/`InnerFinController`/`/payments/callback` 保持无注解。
## T13: 角色能力补齐与 OMS 鉴权前缀修复（实测后修复）

- **Objective**: 按实测结果补齐现实职位缺失的授权，并确认 OMS 权限前缀修复已落地。
- **Requirements**: R3, R7
- **Write set**:
  - `项目文件夹/fci-backend/fci-employee/docs/seed/employee_seed.sql`
  - `项目文件夹/fci-backend/docs/sql/fci_retail_seed.sql`
  - `项目文件夹/fci-backend/fci-oms/fci-oms-core/src/main/java/com/fci/oms/security/HeaderAuthenticationFilter.java`
- **Provides**: 无
- **Consumes**: C-ROLEGRANT@2 (design.md §2.2)
- **Blocked by**: none
- **Deliverable**: 1) OMS `HeaderAuthenticationFilter` 用 `new SimpleGrantedAuthority(perm)`（不加 `ROLE_` 前缀）；2) 两份 seed 的 `employee_role_permission` 段与库内一致补入：店长(role 2) `fin:invoice:view/fin:payment:view`、`pur:supplier:view/pur:po:view/pur:receipt:view`、`stk:stocktake:view/stk:stocktake:manage/stk:transfer:view` 及 `menu:` 祖先；值班经理(role 3) `fin:invoice:view/fin:payment:view`、`pur:po:view/pur:receipt:view` 及祖先；收银员(role 4) `oms:order:manage`；3) 在 fci_retail 执行上述 INSERT（幂等），重新验证 `employee_role_permission` 无重复、ADMIN 仍覆盖全部节点；4) 执行 `mvn -q -DskipTests package -pl fci-oms/fci-oms-core -am` 编译通过。
## T15: 全量账户/角色/授权点复核与越权收敛

- **Objective**: 撤销店长的管理员权限，按现实职位重建全部角色授权，使管理员唯一（仅 1005），并逐账号核对。
- **Requirements**: R3, R7
- **Write set**:
  - `项目文件夹/fci-backend/fci-employee/docs/seed/employee_seed.sql`
  - `项目文件夹/fci-backend/docs/sql/fci_retail_seed.sql`
- **Provides**: C-ROLEGRANT@3
- **Blocked by**: none
- **Deliverable**: `employee_role_permission` 按下方叶子矩阵整表重建（每个叶子自动补齐其 `menu:` 祖先与 `grp:` 一级祖先）；`employee_employee_role` 删除 employee 1 的 ADMIN 行（保留 STORE_MANAGER），管理员仅 employee 5（1005/admin）；两份 seed 与库逐语句一致；输出 11 个角色各自的权限码数量与 6 个抽样账号（1005/1001/1003/1004/1010/1017）的登录权限集合核对结果。

**角色叶子矩阵（role_code → 允许的叶子 perm_code，未列出的码一律不授予）**：

- `ADMIN`(1)：全部 146 个节点（菜单+接口+按钮）。
- `STORE_MANAGER`(2)：`store:store, store:status:update, store:counter, store:counter-shift, store:cashier-shift, store:settlement, store:weighing, store:food-safety, store:handover, store:license, store:reservation`；`oms:order:view, oms:order:manage, oms:after-sale:view, oms:after-sale:manage, oms:delivery:view, oms:delivery:manage, oms:pick:view, oms:pick:manage`；`art:brand:view, art:category:view, art:product:view, art:product:manage, art:sku:view, art:sku:manage, art:price:view, art:price:manage, art:promotion:view, art:promotion:manage, art:shelf:view, art:shelf:manage`；`stk:inventory:view, stk:inventory:manage, stk:batch:view, stk:batch:manage, stk:stocktake:view, stk:stocktake:manage, stk:transfer:view, stk:transfer:manage, stk:waste:view, stk:waste:manage`；`pur:supplier:view, pur:po:view, pur:receipt:view, pur:receipt:manage`；`crm:member:view, coupon:view, coupon:verify, marketing:view`；`fin:bi:view, fin:cost:view, fin:recon:view, fin:invoice:view, fin:payment:view`；`employee:list, employee:edit, employee:leave`；`hr:shift, hr:schedule, hr:attendance, hr:leave, hr:cert`；`approval:list, approval:decide, approval:submit`；`art:price:change, stk:waste:record`。**严禁**：`employee:add/reset/grant/quota`、`role:*`、`perm:list`、`audit:read`、`coupon:manage`、`member:manage/points`、`marketing:manage`、`pur:supplier:manage/po:manage`、`fin:*:manage`、`emp:任何`。
- `DUTY_MANAGER`(3)：`store` 全部 11 码；`oms` 全部 8 码；`art:product:view, art:sku:view, art:category:view, art:price:view, art:price:manage, art:promotion:view, art:shelf:view`；`stk:inventory:view, stk:batch:view, stk:stocktake:view, stk:transfer:view, stk:waste:view, stk:waste:manage`；`pur:po:view, pur:receipt:view`；`crm:member:view, coupon:view, coupon:verify`；`fin:bi:view, fin:recon:view, fin:payment:view`；`employee:list`；`hr:shift, hr:schedule, hr:attendance, hr:leave, hr:cert`；`approval:list, approval:decide, approval:submit`；`art:price:change, stk:waste:record`。**严禁**：`employee:add/edit/reset/grant/quota`、`role:*`、`perm:list`、`audit:read`、`omp:*`、`marketing:*`、`fin:*:manage`、`pur:*:manage`。
- `CASHIER`(4)：`store:cashier-shift, store:counter, store:counter-shift, store:settlement, store:weighing, store:reservation`；`oms:order:view, oms:order:manage`；`crm:member:view, coupon:view, coupon:verify`；`art:price:view`；`approval:submit`。**严禁**：`employee:*`、`hr:*`、`role:*`、`perm:list`、`audit:read`、`fin:*`、`pur:*`、`stk:*`、`art:price:manage`。
- `WAREHOUSE`(5)：`stk` 全部 10 码；`pur:supplier:view, pur:po:view, pur:receipt:view, pur:receipt:manage`；`art:brand:view, art:category:view, art:product:view, art:sku:view`；`oms:pick:view, oms:pick:manage`；`approval:submit`；`stk:waste:record`。**严禁**：`employee:*`、`hr:*`、`role:*`、`perm:list`、`audit:read`、`store:*`、`fin:*`、`crm:*`、`pur:supplier:manage/po:manage`。
- `HR_SPECIALIST`(6)：`employee:list, employee:add, employee:edit, employee:leave, employee:reset, employee:quota`；`hr:shift, hr:schedule, hr:attendance, hr:leave, hr:cert`；`hr:transfer, hr:offboard, hr:report`；`approval:list, approval:submit`；`store:store`。**严禁**：`employee:grant`、`role:*`、`perm:list`、`audit:read`、所有业务模块 manage。
- `PURCHASER`(10)：`pur` 全部 6 码；`art:brand:view, art:category:view, art:product:view, art:sku:view, art:price:view`；`stk:inventory:view, stk:batch:view`；`fin:cost:view`；`approval:submit`。**严禁**：`employee:*`、`hr:*`、`role:*`、`perm:list`、`audit:read`、`store:*`、`oms:*`、`crm:*`、`art:*:manage`。
- `FIN_ACCOUNTANT`(11)：`fin` 全部 10 码；`oms:order:view, oms:after-sale:view`；`store:settlement`；`crm:member:view`；`art:price:view`；`approval:submit`。**严禁**：`employee:*`、`hr:*`、`role:*`、`perm:list`、`audit:read`、`pur:*`、`stk:*`、`oms:*:manage`。
- `REGION_SUPERVISOR`(7)：`art` 全部 7 个 `:view`；`pur` 3 个 `:view`；`stk` 5 个 `:view`；`store` 全部 11 码；`oms` 全部 8 码；`crm:member:view, coupon:view, marketing:view`；`fin` 5 个 `:view`；`omp:alloc, omp:delivery-area, omp:mapping, omp:platform, omp:review, omp:channel:sync`；`employee:list`；`approval:list, approval:decide, approval:submit`；`audit:read`。**严禁**：`role:*`、`perm:list`、`employee:add/edit/reset/grant/quota`、所有 `:manage`（store/oms 单码除外）、`pur:*:manage`、`fin:*:manage`、`marketing:manage`、`coupon:manage`。
- `VERIFY_ROLE_01`(8)、`VERIFY_ROLE_02`(9)：不授予任何权限（0 行；角色本身 `is_deleted=1`）。

**账户矩阵**：`employee 1` 仅 `STORE_MANAGER`（删除 ADMIN 行）；`employee 5` 仅 `ADMIN`；`employee 3/8/9` `DUTY_MANAGER`；`employee 4/12/13/18` `WAREHOUSE`；`employee 6/7` `STORE_MANAGER`（7 另持 `REGION_SUPERVISOR`）；`employee 10/11/14/15/16` `CASHIER`；`employee 17` `HR_SPECIALIST`。`PURCHASER`/`FIN_ACCOUNTANT` 暂不绑定自然人（组织预留角色）。
## T16: art 请求 DTO 的 Byte→Integer（修复 Swagger base64 反序列化 500）

- **Objective**: art 模块所有请求 DTO 的 `Byte` 字段改 `Integer`，消除 Swagger 传 `MQ==` 时的 `HttpMessageNotReadableException`。
- **Requirements**: R6, R8
- **Write set**:
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/dto/SkuSaveCmd.java`
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/dto/ShelfPositionSaveCmd.java`
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/dto/PromotionSaveCmd.java`
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/dto/ProductSaveCmd.java`
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/dto/PricePlanSaveCmd.java`
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/dto/CategorySaveCmd.java`
  - `项目文件夹/fci-backend/fci-art/fci-art-core/src/main/java/com/fci/art/dto/BrandSaveCmd.java`
- **Deliverable**: 上述 Cmd 的 `Byte` 字段全部为 `Integer`；本模块 `service/impl` 对 Cmd 取值处做 `.byteValue()` 适配（实体保持 Byte）；`mvn -q -DskipTests package -pl fci-art/fci-art-core -am` 编译通过。

## T17: oms 请求 DTO 的 Byte→Integer

- **Objective**: oms 模块请求 DTO 的 `Byte` 字段改 `Integer`，消除 Swagger base64 反序列化 500。
- **Requirements**: R6, R8
- **Write set**:
  - `项目文件夹/fci-backend/fci-oms/fci-oms-core/src/main/java/com/fci/oms/dto/OrderCreateCmd.java`
  - `项目文件夹/fci-backend/fci-oms/fci-oms-core/src/main/java/com/fci/oms/dto/OrderItemCmd.java`
  - `项目文件夹/fci-backend/fci-oms/fci-oms-core/src/main/java/com/fci/oms/dto/RefundApplyCmd.java`
  - `项目文件夹/fci-backend/fci-oms/fci-oms-core/src/main/java/com/fci/oms/dto/DeliveryCreateCmd.java`
  - `项目文件夹/fci-backend/fci-oms/fci-oms-core/src/main/java/com/fci/oms/dto/DeliveryDispatchCmd.java`
  - `项目文件夹/fci-backend/fci-oms/fci-oms-core/src/main/java/com/fci/oms/dto/AfterSaleCreateCmd.java`
  - `项目文件夹/fci-backend/fci-oms/fci-oms-core/src/main/java/com/fci/oms/dto/AfterSaleHandleCmd.java`
  - `项目文件夹/fci-backend/fci-oms/fci-oms-core/src/main/java/com/fci/oms/dto/PickSubmitCmd.java`
  - `项目文件夹/fci-backend/fci-oms/fci-oms-core/src/main/java/com/fci/oms/dto/CompensationCreateCmd.java`
- **Deliverable**: 上述 Cmd 的 `Byte` 字段全部为 `Integer`；本模块 `service/impl` 适配；`mvn -q -DskipTests package -pl fci-oms/fci-oms-core -am` 编译通过。

## T18: pur 请求 DTO 的 Byte→Integer（修复供应商保存 500）

- **Objective**: 修复 `POST /suppliers` 因 `supplierType/coopStatus/auditStatus` 为 Byte 导致的 500，并把 pur 全部请求 DTO 的 Byte 改 Integer。
- **Requirements**: R6, R8
- **Write set**:
  - `项目文件夹/fci-backend/fci-pur/fci-pur-core/src/main/java/com/fci/pur/dto/cmd/SupplierSaveCmd.java`
  - `项目文件夹/fci-backend/fci-pur/fci-pur-core/src/main/java/com/fci/pur/dto/cmd/CertificateSaveCmd.java`
  - `项目文件夹/fci-backend/fci-pur/fci-pur-core/src/main/java/com/fci/pur/dto/cmd/PoCreateCmd.java`
  - `项目文件夹/fci-backend/fci-pur/fci-pur-core/src/main/java/com/fci/pur/dto/cmd/PoItemCmd.java`
  - `项目文件夹/fci-backend/fci-pur/fci-pur-core/src/main/java/com/fci/pur/dto/cmd/ReceiptCmd.java`
  - `项目文件夹/fci-backend/fci-pur/fci-pur-core/src/main/java/com/fci/pur/dto/cmd/ReceiptItemCmd.java`
- **Deliverable**: 上述 Cmd 的 `Byte` 字段全部为 `Integer`；`SupplierServiceImpl` 等 impl 适配；`POST /suppliers` 用 `supplierType/coopStatus/auditStatus` 为普通整数（如 1）实测不再 500；`mvn -q -DskipTests package -pl fci-pur/fci-pur-core -am` 编译通过。

## T19: stk 请求 DTO 的 Byte→Integer

- **Objective**: stk 模块请求 DTO 的 `Byte` 字段改 `Integer`。
- **Requirements**: R6, R8
- **Write set**:
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/dto/cmd/BatchSaveCmd.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/dto/cmd/InventorySaveCmd.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/dto/cmd/InventoryLockSaveCmd.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/dto/cmd/InventoryLogCmd.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/dto/cmd/StocktakeSaveCmd.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/dto/cmd/StocktakeItemCmd.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/dto/cmd/TransferOrderSaveCmd.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/dto/cmd/TransferItemCmd.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/dto/cmd/TransferApplyCmd.java`
  - `项目文件夹/fci-backend/fci-stk/fci-stk-core/src/main/java/com/fci/stk/dto/cmd/WasteRecordSaveCmd.java`
- **Deliverable**: 上述 Cmd 的 `Byte` 字段全部为 `Integer`；本模块 `service/impl` 适配；`mvn -q -DskipTests package -pl fci-stk/fci-stk-core -am` 编译通过。