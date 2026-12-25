# CRM 会员经营与促销 · 设计-实现差异报告

> 对照基线：《需求规格说明书》第 5 章 REQ-MEMBER-001~007、第 8 章 REQ-MKT-001~004/006/007、第 11 章 REQ-BEHAV-001~003/005、《系统设计说明书》4.2.7 / 5.1（M07）、《测试报告》M07 9 条用例、《可行性分析报告》MOD-05/06
> 代码基线：`fci-backend/fci-crm`（fci-crm-core / fci-crm-api）
> 数据基线：`fci_retail` 中 `crm_*` 13 张表（86 行测试数据）
> 生成日期：2026-12-25

---

## 1. 结论摘要

CRM 承载 18 条 REQ（全项目最多），设计 9 张表全部落地且字段数一致（153 字段），扩展 4 张表（行为事件、行为授权、会员储值账户与流水）。完成度 11 ✅ / 6 ⚠️ / 1 ❌：会员与储值主链完整，**社群团购与分佣完全缺失**，营销活动配置分裂到 ART、活动复盘与等级流水不完整、注销校验与营销预算审批为 TODO。

| 指标 | 设计（M07） | 实际 |
|---|---|---|
| 表数 | 9 | 13（+4） |
| 字段数 | 153 | 202（设计表 153，新增表 49） |
| Controller | — | 6 个 / 54 个端点（44 外部 + 10 内部） |
| ServiceImpl | MemberService、CouponService、MarketingService 3 个 | 5 个（含 MemberBalance、BehaviorEvent） |
| REQ 完成度 | — | 11 ✅ / 6 ⚠️ / 1 ❌ |

---

## 2. 需求规格完成度

### 2.1 会员（REQ-MEMBER）

| 需求编号 | 需求名称 | 状态 | 实现证据 | 差距说明 |
|---|---|---|---|---|
| REQ-MEMBER-001 | 会员注册（手机号唯一、验证码） | ✅ | `MemberController#register`、`by-phone`；`crm_member` 28 字段、`uk_member_phone` | 验证码流程为接口入参，无短信服务 |
| REQ-MEMBER-002 | 会员信息管理（联系方式/地址/门店、注销清退） | ⚠️ | `MemberController` update/cancel；`MemberServiceImpl:155` 注释「TODO 调 fci-order 校验未完成订单」 | 注销前校验未完成订单未实现（积分/券清退有校验） |
| REQ-MEMBER-003 | 等级与成长值（周期评级、权益、等级流水） | ⚠️ | `MemberController#level`、`/members/levels`；`crm_member_level_config` 13 字段；`crm_member.growth_value` | **无成长值流水表、无周期评级任务、无等级变更记录** |
| REQ-MEMBER-004 | 积分管理（累积/抵扣/兑换/过期/退款扣回） | ✅ | `MemberController` points/changePoints；`crm_points_record` 14 字段（6 种类型含退款扣回）；MQ `order.paid` 加积分 | 积分过期任务未实现 |
| REQ-MEMBER-005 | 储值与余额（充值/赠额/支付/退款/流水） | ✅ | `MemberBalanceController`（recharge/balance/records/pay/refund）；`crm_member_balance`/`crm_member_balance_record`；乐观锁幂等 | 预付卡合规（CON-05）未体现备案/限额 |
| REQ-MEMBER-006 | 画像与分群（RFM 标签、人群圈选） | ✅ | `MarketingController` tags/assign/crowd/preview/crowds:build/tags:refresh；`crm_tag`/`crm_member_tag`；RFM 取 OMS 会员消费统计 `RemoteOrderService` | 标签计算规则为简化规则，无模型 |
| REQ-MEMBER-007 | 沉睡与流失召回（预警、回访、结果记录） | ✅ | `MarketingController` outreach-tasks（create/start/finish/stats）；`crm_outreach_task`/`crm_outreach_receipt` | 自动沉睡触发无定时任务，需手工建任务 |

### 2.2 营销（REQ-MKT）

| 需求编号 | 需求名称 | 状态 | 实现证据 | 差距说明 |
|---|---|---|---|---|
| REQ-MKT-001 | 券模板与预算（类型/门槛/范围/有效期/总量/限领） | ⚠️ | `CouponController`（create/update/detail/stop/page）；`crm_coupon` 26 字段含预算；`MarketingServiceImpl:391` 预算超限审批 TODO | 预算超限审批未接审批中心 |
| REQ-MKT-002 | 券发放与领取（人群发放/自领、余量限领） | ✅ | `CouponController#issue`、`InnerCrmController#issue`；会员券实例 `crm_member_coupon` | 自领接口无独立端点（由发券覆盖） |
| REQ-MKT-003 | 券核销与退回（扫码/线上选券、退款退券） | ✅ | `CouponController` verify/confirm/rollback；MQ `order.paid` 核券、`order.cancelled` 退券；状态 0→1→2 | — |
| REQ-MKT-004 | 促销活动配置（满减/折扣/秒杀/预售/拼团） | ⚠️ | 活动主表在 `art_promotion`（ART start/stop）；CRM 无活动配置接口 | **无满减/折扣规则引擎、无秒杀库存份额、无预售/拼团**；活动归属分裂 |
| REQ-MKT-006 | 社群团购与分佣（开团接龙、集配到点、团长分佣） | ❌ | 无任何团购/团长/佣金表与接口 | **完全未实现** |
| REQ-MKT-007 | 活动效果复盘（核销率/让利/增量/毛利） | ⚠️ | 仅 `outreach-tasks/{id}/stats` 触达统计；券核销率可从 `crm_member_coupon` 统计但无专门接口 | 无活动维度复盘报表，毛利影响未接 FIN |

### 2.3 行为采集（REQ-BEHAV）

| 需求编号 | 需求名称 | 状态 | 实现证据 | 差距说明 |
|---|---|---|---|---|
| REQ-BEHAV-001 | 触点事件采集（下单/支付/自提/评价/退货） | ✅ | `BehaviorController#report`；`crm_behavior_event` 19 字段；MQ 事件可转行为事件 | 采集范围以显式上报为主，非全自动埋点 |
| REQ-BEHAV-002 | 事件标准化（会员 ID/SKU/门店/渠道归一） | ⚠️ | 事件字段含 member/sku/store/channel；有 `crm_behavior_consent` | 无跨渠道身份归一（手机号合并）与去重逻辑 |
| REQ-BEHAV-003 | 标签计算（偏好/价格敏感/活跃度） | ✅ | `MarketingController#refreshTags`；`crm_tag`/`crm_member_tag` | 规则简化为标签分配，无统计模型 |
| REQ-BEHAV-004 | 数据供给 BI（ETL/数据集市） | ✅ | `BehaviorController#dataset`（GET /behavior/dataset） | 无独立 ETL，接口直供 |
| REQ-BEHAV-005 | 合规与授权（最小必要、授权留痕、可撤回、匿名化） | ✅ | `BehaviorController#consent`；`crm_behavior_consent` 11 字段；注销匿名化字段 `anonymized_flag` | 撤回后的历史数据处理未定义 |

---

## 3. 系统设计差异

### 3.1 数据模型

| 设计表 | 实际表 | 字段数 | 差异 |
|---|---|---|---|
| t_coupon | crm_coupon | 26 / 26 | 一致 |
| t_member | crm_member | 28 / 28 | 一致 |
| t_member_coupon | crm_member_coupon | 18 / 18 | 一致 |
| t_member_level_config | crm_member_level_config | 13 / 13 | 一致 |
| t_member_tag | crm_member_tag | 10 / 10 | 一致 |
| t_outreach_receipt | crm_outreach_receipt | 15 / 15 | 一致 |
| t_outreach_task | crm_outreach_task | 18 / 18 | 一致 |
| t_points_record | crm_points_record | 14 / 14 | 一致 |
| t_tag | crm_tag | 11 / 11 | 一致 |
| — | crm_behavior_event | — / 19 | 新增：用户行为事件 |
| — | crm_behavior_consent | — / 11 | 新增：行为授权留痕 |
| — | crm_member_balance | — / 9 | 新增：会员储值账户 |
| — | crm_member_balance_record | — / 10 | 新增：会员储值流水 |

### 3.2 接口差异

- 设计 M07 8 个核心接口 → 实际 44 个外部端点 + 10 个内部端点，覆盖会员、储值、券、标签/人群、触达、行为 6 类资源。
- 实际保留了 `GET /coupons/:usable` 的冒号风格；大部分为 REST 风格。
- 内部契约 10 个：会员快照（id/phone）、加积分、发券/验券/确认/回滚（含券实例版本）、触达回执，供 OMS/STORE 调用。

### 3.3 服务与规则

- 设计 3 个服务 → 实际 5 个 ServiceImpl（Member/MemberBalance/Coupon/Marketing/BehaviorEvent）。
- 已实现规则：会员手机号唯一；积分按实付累积、退款扣回；券状态机 0→1→2 与回滚；储值账户乐观锁；人群圈选；触达任务状态机；行为授权留痕。
- 未实现规则：等级周期评级与成长值流水；团购分佣；活动效果多维复盘；注销前未完成订单校验；营销预算审批。

### 3.4 架构差异（模块级）

- **营销职责三分**：ART 持活动主表、CRM 持券/人群/触达、OMP 持渠道投放，无统一营销活动聚合根；需求第 8 章把 MKT 作为一个子系统，实际拆散在三域。
- **储值属新增**：系统设计 2.3 明确「储值/预付卡因资金合规本期不做」；实际实现储值账户与流水（`crm_member_balance*`），与设计范围声明冲突，需在文档中更新范围。
- **RFM 依赖订单**：`RemoteOrderService` 提供会员消费统计（memberOrderStat），CRM 用它算标签，跨域调用已接。
- **MQ 消费方**：`order.paid` 核券+加积分、`order.cancelled` 退券，消费幂等表落地。

---

## 4. 差异分级与整改建议

| 编号 | 差异 | 级别 | 影响 | 建议 |
|---|---|---|---|---|
| CRM-D01 ✅ | 社群团购与分佣完全缺失 | P2（原低优先级） | REQ-MKT-006 无落点 | 建 `crm_group_buy`/`crm_group_member`/`crm_commission` 与接口，或明确不做并修需求 |
| CRM-D02 ❌ | 营销活动配置分散、无规则引擎 | P1 | REQ-MKT-004 满减/折扣/秒杀不可配置 | 建立营销活动中心（活动主表 + 规则 JSON + 参与商品），ART 仅保留商品活动价 |
| CRM-D03 ✅ | 等级成长值无流水/无周期评级 | P1 | REQ-MEMBER-003 权益变更不可追溯 | 增 `crm_growth_record` 与评级任务 |
| CRM-D04 ✅ | 注销前未完成订单校验 TODO | P1 | REQ-MEMBER-002 合规风险 | 接 OMS `unfinished-count` 校验后拒绝注销 |
| CRM-D05 ✅ | 营销预算审批 TODO | P2 | REQ-MKT-001 预算超限无管控 | 接 employee `/approvals` |
| CRM-D06 ✅ | 储值范围与设计声明冲突 | P1 | 设计 2.3 明确本期不做储值 | 更新设计范围为「储值已纳入」，并补预付卡合规措施 |
---

## 实现状态（2026-12-25 补齐）

> 图例：✅ 已补齐（含简化/mock 实现）；❌ 按「架构改造直接抛弃」要求不实现。

### 本模块落地内容
- 新增 `crm_growth_record`、`crm_group_buy`、`crm_group_member`、`crm_commission` 表与 `CrmExtController`：成长值流水/评级、团购开团/参团/成团/佣金、触达预算审批（写员工审批表）。
- `MemberServiceImpl.cancelMember` 已接 OMS `countUnfinishedOrders`，存在未完成订单拒绝注销。
- CRM-D02（营销活动中心重构）按架构改造要求放弃；CRM-D01 为简化版团购分佣。

### 前端入口
- 统一入口：`/app/ext-tools`「扩展能力中心」（SYS/ART/PUR/STK/STORE/OMP/OMS/CRM/FIN 九个页签，覆盖本模块全部扩展接口，含查询与写操作表单）。

### 数据库与验证
- 新增表已执行落库（本机 MySQL `fci_retail`），建表语句已追加至 `docs/sql` 对应模块 DDL 与 `fci_retail_schema.sql`。
- 扩展测试数据见 `docs/sql/15_ext_mock_data.sql`。
- 外部依赖（支付渠道/电子发票/第三方平台/天气）均为随机 mock，不接真实外部系统。
