# -*- coding: utf-8 -*-
"""生成《fci-crm 会员经营与促销模块设计说明书》。

约束：正文宋体、标题微软雅黑、全文黑白/灰、无蓝色；图片按 A4 自适应。
所有设计结论以 fci-crm-core 现有代码为准。
"""
import os
import sys

BASE = r"E:/AAAmy/system-design/项目文件夹/fci-backend/fci-crm"
TOOLS = r"E:/AAAmy/system-design/tools"
IMG = os.path.join(BASE, "docs", "图")
OUT = os.path.join(BASE, "模块设计.docx")

sys.path.insert(0, TOOLS)
from module_doc_template import ModuleDoc  # noqa: E402

doc = ModuleDoc(
    "fci-crm 会员经营与促销模块设计说明书",
    "智慧零售全链路BI系统 · 模块 M07 会员经营与促销 · 子系统 CRM",
    [
        "模块代号：M07 会员经营与促销",
        "服务名：fci-crm ｜ 端口：9101 ｜ 库：fci_retail",
        "代码基线：fci-crm-core / com.fci.crm（MyBatis-Plus）",
        "文档口径：以现有代码为准 ｜ 生成日期：2026-12-23",
    ],
)

# ============================================================
# 1 模块概述与范围
# ============================================================
doc.h1("1  模块概述与范围")

doc.para(
    "fci-crm（会员经营与促销域，模块代号 M07）是果链智联智慧零售全链路 BI 系统中面向会员资产与营销"
    "的经营域微服务。模块以 Spring Cloud 微服务形态交付，采用 Maven 多模块结构拆分为 fci-crm-api"
    "（对外 Feign 契约与 DTO）与 fci-crm-core（业务实现）两个子模块，核心代码位于 fci-crm-core，"
    "根包为 com.fci.crm。服务对外端口固定为 9101，注册于 Nacos，业务库为 MySQL 8 的 fci_retail 库，"
    "缓存与内部签名防重放依赖 Redis，异步交易事件消费依赖 RabbitMQ。",
    indent=True,
)

doc.para(
    "技术栈方面：持久层使用 MyBatis-Plus 3.5.7（实体以 @TableName 映射 crm_* 表，逻辑删除走 "
    "@TableLogic + is_deleted，审计时间字段由 CrmModuleConfig 的 CrmMetaObjectHandler 自动填充）；"
    "接口文档使用 springdoc-openapi（直连 Swagger）；鉴权由 fci-security 的 HeaderAuthenticationFilter "
    "还原网关注入的 X-User-Id/X-Perms 并转换为 Spring Security 的 hasAuthority 校验；内部接口经 "
    "InnerAuthFilter 以 fci.inner.secret 做签名与 nonce 防重放；跨服务调用统一 OpenFeign；异步事件经 "
    "RabbitMQ 的 fci.trade 主题交换机订阅 order.paid / order.cancelled。",
    indent=True,
)

doc.h2("1.1  业务范围")
doc.para(
    "本模块覆盖的业务范围（均对应代码真实实现的 Controller/Service）：①会员档案与等级——注册（手机号幂等）、"
    "详情、按手机号查询、分页、资料更新、注销（匿名化）以及会员等级配置与折扣率/积分倍率查询；②积分记账——"
    "积分调整（消费获积/退款扣回/兑换/过期/人工/赔付六类 change_type）、积分流水、临期积分统计，并通过"
    "交易事件异步记账；③会员储值——储值充值（含赠送）、余额支付扣款、退款回冲、账户查询与流水，采用版本号"
    "乐观锁与 ref_no 幂等；④优惠券——券模板 CRUD、停止发放、批量发券、可用券清单、核销校验（0→1 锁定）、"
    "核销确认（1→2 已使用）、整单退款退券；⑤标签画像——标签定义、会员打标（当日快照 upsert）、RFM 标签刷新；"
    "⑥人群圈选与营销触达——人群规模预览、条件圈选、触达任务创建/启动/结束/统计、回执上报；⑦用户行为——"
    "行为事件采集（幂等、标准编码、匿名化）、事件分页、BI 标准化数据集导出、行为授权与撤回。",
    indent=True,
)

doc.h2("1.2  不做的范围")
doc.para(
    "以下能力不在本模块实现，边界与代码中的 TODO 一致：①电子秤、小票/标签打印机、钱箱等硬件驱动与"
    "硬件交互；②第三方支付清结算、真实短信/小程序订阅消息通道的发送（模块只落回执与统计，真实发送由外部"
    "通道完成后经 /inner/crm/outreach/receipt 回调）；③独立埋点平台（仅采集系统内业务事件，不采集设备级"
    "行为轨迹）；④跨域的审批中心（fci-employee 审批）与订单域（fci-oms 未完成订单/RFM 订单统计）——"
    "RemoteApprovalService、RemoteOrderService 仅声明 Feign 客户端，当前无实际调用，相关校验以 TODO 占位；"
    "⑤促销活动的库存份额隔离、拼团接龙、渠道投放等属 OMP/营销活动子系统范围，不在本模块。",
    indent=True,
)

doc.h2("1.3  数据表与跨域依赖")
doc.para(
    "数据层共有 13 张以 crm_ 为前缀的业务表，外加 1 张无前缀的 MQ 幂等表 t_trade_event_consume（交易事件"
    "消费去重）。13 张 crm_ 表在功能上分为四组：核心会员经营 9 张（crm_member、crm_member_level_config、"
    "crm_points_record、crm_coupon、crm_member_coupon、crm_tag、crm_member_tag、crm_outreach_task、"
    "crm_outreach_receipt），储值 2 张（crm_member_balance、crm_member_balance_record），行为采集 2 张"
    "（crm_behavior_event、crm_behavior_consent）。需要特别说明：权威《系统设计说明书》4.2.7 按“会员经营与"
    "促销”只列了 9 张表，储值在总体设计中被标注为“本期不做（资金合规）”，行为采集在需求规格中单列为 BEHAV"
    "子系统；而 fci-crm 代码已把储值与行为采集一并落地，故以代码为准为 13 张 crm_ 表，相关差异见第 4 章。",
    indent=True,
)
doc.para(
    "跨域依赖分两个方向。对外提供（入向 Feign，实现于 InnerCrmController，契约声明于 RemoteCrmService）："
    "snapshot、snapshotByPhone、addPoints、issueCoupon、verifyCoupon、verifyCouponByInstance、confirmCoupon、"
    "confirmCouponByInstance、rollbackCoupon 共 9 个方法，消费方主要为 fci-oms（订单域 6 个：snapshot、"
    "addPoints、issueCoupon、verifyCoupon、confirmCoupon、rollbackCoupon 及其按实例变体）与 fci-store"
    "（收银台 snapshotByPhone）。对内声明（出向 Feign，当前仅声明未调用）：RemoteApprovalService 指向"
    "fci-employee 的 POST /approvals（大额积分调整/批量发券/触达预算审批），RemoteOrderService 指向 fci-oms "
    "的未完成订单计数与会员 90 天消费统计（注销校验与 RFM 标签）；此外订单支付成功/取消经 MQ 主题 "
    "fci.trade 的 order.paid / order.cancelled 驱动核券、加积分与退券。",
    indent=True,
)
doc.bullet("运行依赖：MySQL 8（fci_retail 库，需先执行 docs/ddl 下建表脚本与等级种子数据）、Redis（内部签名防重放）、Nacos（注册/配置）、RabbitMQ（交易事件）。")
doc.bullet("权限模型：会员 member:manage/member:view/member:points；优惠券 coupon:manage/coupon:view/coupon:verify；营销 marketing:manage/marketing:view；行为 behavior:collect/behavior:view/behavior:consent。")
doc.bullet("内部接口保护：/inner/crm/** 不经过 @PreAuthorize，由 fci-security 的 InnerAuthFilter 校验签名与 nonce，网关不对外暴露该前缀。")

doc.h2("1.4  关键设计约束")
doc.para(
    "本模块在实现上贯穿四条关键约束。①并发一致：积分余额以 CAS（条件 UPDATE … WHERE points_balance=before）"
    "防止并发丢单，储值余额以 crm_member_balance.version 乐观锁配合至多 3 次重试防止覆盖写，券核销以 status "
    "条件更新（0→1、1→2）防止并发占用，所有冲突均转为业务异常而非静默成功。②幂等：积分以 "
    "(memberId,source,changeType,refNo) 判重、储值以 (memberId,changeType,refNo) 联合唯一键判重、券确认以 "
    "status=2 直接返回、交易事件以 (eventId,consumer) 抢占幂等键，重复请求返回首次结果或安全跳过，避免重复记账"
    "与重复发券。③降级与解耦：审批中心与订单域的 Feign 客户端仅声明不调用，注销的未完成订单校验与 RFM 的订单"
    "统计以 TODO 占位，触达任务发券异常被捕获而不阻断任务，保证主流程在跨域不可用时仍可用。④审计与合规：敏感"
    "操作写 operator_emp_id 留痕，会员注销执行“法定字段留存、其余匿名化”，行为事件按授权状态脱敏、撤回即对"
    "历史事件匿名化，满足个人信息最小必要与可追溯要求。",
    indent=True,
)

# ============================================================
# 2 主要业务清单
# ============================================================
doc.h1("2  主要业务清单")
doc.para(
    "下表汇总本模块 11 项主要业务的入口 Controller 与路径、核心 Service 方法、涉及的核心表与主要错误码，"
    "作为第 3 章设计图的索引。表中方法名、错误码均为 fci-crm-core 代码中的真实标识。",
    indent=True,
)
biz_rows = [
    ["会员档案与等级", "MemberController（/members）", "MemberServiceImpl.register/getMember/getByPhone/pageMembers/updateMember/cancelMember/getMemberLevel/listLevels", "crm_member、crm_member_level_config", "MBR_001/MBR_004/MBR_005"],
    ["积分记账与流水", "MemberController（/members/{id}/points）、InnerCrmController（/inner/crm/members/{id}/points）", "MemberServiceImpl.changePoints/pagePoints/snapshot", "crm_points_record、crm_member", "MBR_001/MBR_003/MBR_005"],
    ["会员储值", "MemberBalanceController（/members/{id}/balance/*）", "MemberBalanceServiceImpl.recharge/pay/refund/getBalance/pageRecords", "crm_member_balance、crm_member_balance_record", "MBR_003/MBR_005、COMMON_400/409"],
    ["优惠券模板", "CouponController（/coupons）", "CouponServiceImpl.createTemplate/updateTemplate/getTemplate/stopTemplate/pageTemplates", "crm_coupon", "MKT_001/MKT_006"],
    ["批量发券", "CouponController（POST /coupons/{id}/issue）、InnerCrmController", "CouponServiceImpl.issue", "crm_member_coupon、crm_coupon", "MKT_006/MKT_007/MKT_008"],
    ["券核销与退券", "CouponController（/coupons/verify、/confirm、/rollback）、InnerCrmController", "CouponServiceImpl.verify/verifyByInstance/confirmUse/confirmUseByInstance/rollback", "crm_member_coupon、crm_coupon", "MKT_001/002/003/004/005/006/009"],
    ["标签与画像", "MarketingController（/tags、/tags/assign、/marketing/tags:refresh）", "MarketingServiceImpl.createTag/pageTags/assignTags/refreshTags", "crm_tag、crm_member_tag", "MKT_001"],
    ["人群圈选", "MarketingController（/crowd/preview、/marketing/crowds:build）", "MarketingServiceImpl.previewCrowd/buildCrowd", "crm_member、crm_member_tag", "MKT_001"],
    ["营销触达", "MarketingController（/outreach-tasks*）", "MarketingServiceImpl.createTask/startTask/finishTask/taskStats/reportReceipt", "crm_outreach_task、crm_outreach_receipt", "MKT_001/MKT_006"],
    ["用户行为采集", "BehaviorController（/behavior/events、/dataset、/consent）", "BehaviorEventServiceImpl.report/pageEvents/dataset/applyConsent", "crm_behavior_event、crm_behavior_consent", "BEHAV_001/004/005"],
    ["交易事件消费", "MQ 队列 q.crm.order-paid / q.crm.order-cancelled", "TradeEventConsumeService.consume/recordFailure（调 changePoints/confirmUse/rollback）", "t_trade_event_consume、crm_points_record、crm_member_coupon", "—（异常重试后进死信 DLQ）"],
]
doc.table(["业务", "入口 Controller（路径）", "核心 Service 方法", "核心表", "主要错误码"], biz_rows,
          widths=[1.0, 1.7, 2.05, 1.0, 0.65], font_size=8)
doc.para(
    "上述 11 项业务相互协同：会员档案与等级为积分、券、储值提供身份、折扣率与积分倍率口径；积分与储值分别以"
    "“流水 + 缓存”模式维护会员资产；优惠券由模板与实例两层支撑发放与核销，核销结果回写订单；标签与圈选为"
    "触达任务提供人群基础，触达任务可选随发券，形成“圈选—触达—发券—转化”的闭环；用户行为采集在采集成功后"
    "尽力触发该会员的 RFM 标签刷新，并受授权撤回的匿名化约束；交易事件消费则以 MQ 方式把订单支付/取消的副作用"
    "（核券、加积分、退券）落回 CRM，保证最终一致。",
    indent=True,
)
doc.para(
    "数据归属与生命周期方面，本模块数据可分为状态型与流水型两类。状态型数据（会员、等级配置、储值账户、券模板"
    "与实例、标签定义、触达任务与回执）以主键加状态字段描述当前值，支持软删除与状态机流转；流水型数据（积分"
    "流水、储值流水）只增不改，作为事实来源保留完整 before/after 轨迹，其中积分流水的 expire_date 用于临期提醒"
    "与过期清零，储值流水以 ref_no 支撑幂等。行为事件表按 idempotent_key 幂等、以 anonymized 标记匿名化状态，"
    "授权留痕表每次授权或撤回追加一行以满足可追溯。全部业务表均带 create_time/update_time（部分流水仅 "
    "create_time），由 MetaObjectHandler 自动填充，逻辑删除统一以 is_deleted 过滤，保证软删除后订单与报表的"
    "会员维度不被物理切断。",
    indent=True,
)

# ============================================================
# 3 各业务设计图与说明
# ============================================================
doc.h1("3  各业务设计图与说明")
doc.para(
    "本章按业务给出 10 张设计图（用例图 1、时序图 3、活动/流程图 3、泳道图 1、状态图 1、类图 1），"
    "每张图后说明关键流程、分支、状态与边界，均以 fci-crm-core 现有代码绘制，仅表达代码真实存在的分支与状态。",
    indent=True,
)
doc.para(
    "为便于索引，图与业务的对应关系如下：图 3-1 覆盖全域用例；图 3-2 与图 3-6 分别以时序与活动两种视角刻画积分"
    "记账（changePoints）；图 3-3 与图 3-7 刻画券核销（verify/confirm 与 doVerify 分支）；图 3-4 刻画储值充值/"
    "支付（recharge/pay 的 CAS 与幂等）；图 3-5 为持券状态机；图 3-8 为营销触达执行的跨角色泳道；图 3-9 为"
    "交易事件 MQ 消费与重试/死信流程；图 3-10 为领域类图。凡是跨域或尚未实现的分支（如订单域注销校验、审批"
    "中心、真实发送通道），均在对应图注中明确标注，避免把设计意图误读为既有实现。",
    indent=True,
)

doc.h2("3.1  会员经营与促销域用例图")
doc.figure(os.path.join(IMG, "01_CRM域用例图.png"), "图 3-1  fci-crm 会员经营与促销域用例图",
    ["图中按代码梳理三类业务角色（运营/会员管理员、门店收银员/客服、会员）与一类系统参与者（其他微服务 "
     "fci-oms / fci-store）。运营管理员覆盖会员档案、积分、储值、券模板、发券、标签、圈选、RFM 刷新与触达任务；"
     "收银员/客服聚焦会员查询、积分与券核销；会员端参与储值、核销、行为采集与授权撤回；其他微服务经 "
     "/inner/crm/** 调用会员快照、积分记账与券核销。批量发券 include 券核销的核销动作，触达任务 include 人群圈选"
     "与随任务发券，体现 MarketingServiceImpl.startTask 调 couponService.issue 的真实编排。"])

doc.h2("3.2  会员积分记账时序图")
doc.figure(os.path.join(IMG, "02_会员积分记账时序图.png"), "图 3-2  会员积分调整时序图（MemberServiceImpl.changePoints）",
    ["调用入口为管理端 POST /members/{id}/points 或内部 addPoints。changePoints 先 requireMember 校验存在（否则 "
     "MBR_001），再校验 status==1 正常（否则 MBR_005），pointsChange 为空或 0 抛 MBR_003。随后按 "
     "(memberId+source+changeType+refNo) 查重，命中则直接返回已有流水（幂等）。计算 after=before+change，"
     "若 after<0 抛 MBR_003 积分余额不足；写 crm_points_record 流水后，仅当 changeType=1 消费获积且为正时累加 "
     "growth/total，并调 resolveLevelCode 重算等级；最后以 points_balance=before 为条件 CAS 更新 crm_member，"
     "更新行数为 0 说明并发改动，抛 MBR_003 请重试。边界：等级升级即时发生且“升级不降级”（见 4 章差异项）。"])

doc.h2("3.3  优惠券核销时序图")
doc.figure(os.path.join(IMG, "03_优惠券核销时序图.png"), "图 3-3  优惠券核销时序图（verify 0→1，confirm 1→2）",
    ["核销分两段式：verify 先 requireMemberCoupon 取持券实例（查无抛 MKT_001），进入 doVerify：若未使用且 "
     "validTo<now，先置 status=3 已过期并抛 MKT_002；已过期或已过期状态抛 MKT_002；status!=0 抛 MKT_006。"
     "接着校验门槛（orderAmount<thresholdAmount→MKT_003）、渠道（不在 channelLimit→MKT_005）、叠加互斥"
     "（stackable=0 且 promoApplied=true→MKT_004），计算抵扣额后以 status=0 为条件 CAS 置 status=1 使用中并写 "
     "discountAmount，更新 0 行抛 MKT_006。confirm 时若已 status=2 直接返回（幂等、不重复累加 used_num），"
     "status!=1 抛 MKT_006，CAS 置 status=2 并 used_num+1。MQ order.paid 场景经 TradeEventConsumeService.applyPaid "
     "调 confirmUse 完成确认。"])

doc.h2("3.4  储值充值/支付时序图")
doc.figure(os.path.join(IMG, "04_储值充值支付时序图.png"), "图 3-4  储值充值/支付时序图（乐观锁 CAS + ref_no 幂等）",
    ["储值以 crm_member_balance 为账户事实快照、crm_member_balance_record 为流水明细。recharge 先 "
     "requireActiveMember（非正常抛 MBR_005），校验金额非负且 amount+gift>0（否则 COMMON_400），按 "
     "(memberId,changeType=1,refNo) 判断是否已入账，命中则幂等返回 getBalance；否则 getOrCreateAccount 后循环至多 "
     "3 次 applyDelta(id,version,delta) 做乐观锁更新，成功则写充值/赠送流水，失败 reload 重取版本后重试，"
     "三次仍失败抛 COMMON_409。pay 同理以 changeType=2 幂等去重，无账户或扣减后为负抛 MBR_003 储值余额不足。"
     "refund 以 changeType=3 回冲。边界：余额不直接改流水，以版本号保证并发一致性。"])

doc.h2("3.5  会员持券状态机")
doc.figure(os.path.join(IMG, "05_会员持券状态机.png"), "图 3-5  会员持券状态机（crm_member_coupon.status）",
    ["状态取值依据 CrmConstants：0 未使用、1 使用中、2 已使用、3 已过期、4 已退回。发券或退券恢复进入 0；"
     "verify 以 CAS 将 0→1；confirm（或 MQ order.paid）将 1→2；verify 发现 validTo<now 时 0→3。rollback 要求 "
     "fullRefund=true 且当前为 2 已使用，未过期回到 0、已过期落 3。注意：CrmConstants.COUPON_ROLLED_BACK=4 虽"
     "定义，但 CouponServiceImpl.rollback 仅落 0 或 3，从不停留于 4，属设计遗留态（见第 4 章差异项）；"
     "verify 仅在 status=0 时可用，其余状态抛 MKT_006；rollback 在 fullRefund 非真时直接抛 MKT_009。"])

doc.h2("3.6  积分调整活动图")
doc.figure(os.path.join(IMG, "06_积分调整活动图.png"), "图 3-6  积分调整活动图（changePoints 全分支）",
    ["活动图完整展开 changePoints 的判定顺序：会员存在性（否→MBR_001）→状态正常（否→MBR_005）→变动非零"
     "（否则 MBR_003）→幂等查重（命中→返回已有流水）→非负校验（after<0→MBR_003 余额不足）→写流水→"
     "（消费获积时）累加成长值与累计积分→resolveLevelCode 重算等级→CAS 更新余额（0 行→MBR_003 并发）→返回 VO。"
     "该图与图 3-2 时序图互补，突出所有异常出口均以 BizException 携带 CrmErrors 码返回。"])

doc.h2("3.7  券核销校验活动图")
doc.figure(os.path.join(IMG, "07_券核销校验活动图.png"), "图 3-7  券核销校验活动图（doVerify 全分支）",
    ["活动图展开 doVerify 的全部拒绝分支：券不存在→MKT_001；未使用但已过 validTo→置已过期并 MKT_002；"
     "已过期→MKT_002；非未使用→MKT_006；门槛不足→MKT_003；渠道不符→MKT_005；互斥→MKT_004；最后 CAS 0→1，"
     "并发占用（0 行）→MKT_006；成功返回抵扣额与应付额。所有校验按代码顺序排列，先过期与状态、后业务规则，"
     "与图 3-3 的消息顺序一致。"])

doc.h2("3.8  营销触达执行泳道图")
doc.figure(os.path.join(IMG, "08_触达任务执行泳道图.png"), "图 3-8  营销触达任务执行泳道图",
    ["泳道分为运营（管理端）、营销服务 MarketingService、外部通道三列。createTask 校验人群（TAG 需 tagId、"
     "CUSTOM 需 crowdJson，否则 MKT_001），任务落 status=0 待执行；startTask 解析人群（TAG 取最新 calc_date 快照、"
     "CUSTOM 解析 memberIds），逐会员生成 sendStatus=0 待发送回执（已存在则跳过），若任务含 couponId 则调 "
     "couponService.issue 批量发券且限领/售罄异常被 try-catch 忽略不阻断，任务置 status=1 执行中；外部通道实际"
     "发送后经 reportReceipt 回写 sendStatus/arriveTime/convert；finishTask 将 1→2 已完成；taskStats 按回执统计"
     "发送/失败/到达/点击/转化与成本。"])

doc.h2("3.9  交易事件消费流程图")
doc.figure(os.path.join(IMG, "09_交易事件消费流程图.png"), "图 3-9  交易事件消费流程图（OrderTradeListener / TradeEventConsumeService）",
    ["OrderTradeListener 以手动 ack 监听 q.crm.order-paid / q.crm.order-cancelled。consume 先按 (eventId+consumer) "
     "查 t_trade_event_consume，已成功则跳过并 ack；否则插入/更新为处理中，paid 分支执行 confirmUse 核券与 "
     "changePoints 加积分（source=ORDER、refNo=orderNo），cancelled 分支执行 rollback 退券（fullRefund=true），"
     "成功后置成功并 ack。异常时 recordFailure 以 REQUIRES_NEW 独立事务累计重试计数：重试<3 重新入队，≥3 以 "
     "basicNack requeue=false 转死信队列 DLQ。边界：幂等键抢占与业务副作用在同一消费事务内提交。"])

doc.h2("3.10  领域类图")
doc.figure(os.path.join(IMG, "10_CRM领域类图.png"), "图 3-10  fci-crm 领域类图",
    ["类图列出 14 个实体（13 张 crm_ 表 + t_trade_event_consume）及其关键字段与聚合/关联关系：Member 聚合积分"
     "流水、储值账户与流水、持券、会员标签、行为事件与授权，并按 levelCode 关联 MemberLevelConfig；Coupon 一对多 "
     "MemberCoupon；Tag 一对多 MemberTag；OutreachTask 一对多 OutreachReceipt 并可选关联 Tag/Coupon。下层为 5 个"
     " Service 接口（MemberService、MemberBalanceService、CouponService、MarketingService、BehaviorEventService）。"
     "字段名、类型与表名与代码实体逐一对应，详见第 5 章。"])

# ============================================================
# 4 一致性核对
# ============================================================
doc.h1("4  「设计文档 vs 代码」一致性核对")
doc.para(
    "下表逐条列出权威设计文档（需求规格说明书会员/营销章节、系统设计说明书 4.2.7、接口契约 MemberService.md / "
    "CouponService.md、91_错误码字典、92_REST 接口一览）中的设计点，与 fci-crm-core 现有代码比对，"
    "标注是否一致并给出以代码为准的修正说明。",
    indent=True,
)
chk_rows = [
    ["表数量与前缀", "系统设计说明书 4.2.7：会员经营与促销 9 张表，t_ 前缀", "13 张 crm_ 前缀（核心 9 + 储值 2 + 行为 2），另 t_trade_event_consume", "否", "以代码为准：统一 crm_ 前缀，储值与行为采集并入本模块"],
    ["储值业务边界", "系统设计说明书：储值/预付卡因资金合规本期不做", "crm_member_balance / _record 已实现充值/支付/退款，版本号乐观锁", "否(范围扩展)", "代码已落地储值账户与流水，需回填需求说明"],
    ["会员等级升级时机", "MemberService.md：成长值升级由日终任务重算，读接口不做升级判定", "changePoints 内即时 resolveLevelCode 升级；getMemberLevel 确实只读", "部分", "以代码为准：调分即时重算等级，升级不降级"],
    ["积分倍率放大", "MemberService.md addPoints：每 1 元 1 分并按等级 points_rate 放大", "changePoints 直接 += pointsChange，未乘 points_rate", "否", "代码未实现倍率放大，points_rate 仅快照返回"],
    ["积分并发控制", "MemberService.md：UPDATE … WHERE id 行锁保证 before/after 连续", "CAS WHERE points_balance=before，0 行抛 MBR_003 重试", "否", "以代码为准：乐观锁 CAS + 有限重试，非行锁串行"],
    ["券状态机终态 4", "CouponService.md：0→1→2，1/2→0 或 3，→4 已退回", "rollback 仅落 0(未使用) 或 3(已过期)，从不写 4", "部分", "以代码为准：4 为遗留常量，退回落未使用或已过期"],
    ["券核销幂等", "CouponService.md：同 (couponCode,orderId) 重复调用返回首次结果", "verify 重复（已为 1）抛 MKT_006；confirm 已 2 幂等返回", "否", "verify 非幂等(抛异常)，confirm 幂等"],
    ["部分退款判定", "CouponService.md：由退款单金额 vs 订单实收比较，不由调用方传布尔", "由入参 fullRefund 布尔判定，false 直接 MKT_009", "否", "以代码为准：调用方传布尔，未比对退款金额"],
    ["发券接口形态", "CouponService.md issueCoupon(memberId,couponId,channel,num) 单会员返回券码 List", "CouponIssueCmd 批量 memberIds 循环发放，InnerCrm.issue 返回首个实例", "否", "以代码为准：批量发放、返回单实例"],
    ["会员注销-未完成订单", "MemberService.md cancelAccount：前置无未完结订单", "cancelMember 仅校验积分=0、无可用券；订单校验 TODO（订单域未接入）", "否(声明未接入)", "RemoteOrderService 仅声明未调用，保留 TODO"],
    ["会员注销-匿名化", "契约：phone/member_no 保留密文、清 t_member_tag、写 legal_retain_until", "phone 置 'DEL{id}'、name/openId/unionId 置 null；未清 tag、未写 legal_retain_until", "否", "以代码为准：phone 置占位符非密文"],
    ["错误码口径", "91_错误码字典：MBR_001~005、MKT_001~009，无 BEHAV 码段", "一致使用 MBR_/MKT_，另 BEHAV_001/004/005；储值不足复用 MBR_003", "部分", "储值不足沿用 MBR_003 语义；BEHAV_ 不在字典码段表"],
    ["REST 路径与分页", "92_REST：/api/v1 前缀、pageNum/pageSize、:action 动作", "模块内无 /api/v1（网关加），分页 current/size，动作端点混用 /{id}/cancel 与 :usable", "否", "以代码为准：模块内不带版本前缀，分页为 current/size"],
    ["RFM 标签数据源", "crm-module.md：RFM 依赖订单域 RemoteOrderService（TODO）", "refreshTags 直接用 member.lastOrderTime/orderCount/totalAmount 冗余字段计算", "否", "以代码为准：用会员冗余字段，不调订单域"],
    ["内部 Feign 契约", "RemoteCrmService 9 方法含 verify-by-instance / confirm-by-instance", "InnerCrmController 全部实现，方法级完整路径 /inner/crm/**", "是", "—"],
]
doc.table(["设计点 / 图", "设计文档口径", "代码实际", "是否一致", "以代码为准的修正说明"], chk_rows,
          widths=[1.2, 1.6, 1.75, 0.6, 1.25], font_size=7.5)
doc.para(
    "核对结论：本模块核心业务——会员档案与幂等注册、积分流水与余额 CAS、券两段式状态机与门槛/渠道/互斥校验、"
    "储值乐观锁与 ref_no 幂等、触达任务与回执统计、行为授权匿名化——与设计文档总体一致。主要偏差点集中在四类："
    "①范围与命名（储值/行为并入、表前缀 t_→crm_）；②积分规则（倍率未放大、等级由日终改即时）；③券退款与幂等"
    "（按布尔判定、状态 4 未用、verify 非幂等）；④跨域降级（订单域注销校验/RFM 未接入）。上述偏差均已在图中"
    "按代码真实行为体现，不做超出代码的臆测设计。特别地，任务口径中的“CRM_ 错误码”在代码实际为 MBR_ 前缀（历史"
    "文档以子系统简称 CRM 指代会员，码段沿用 MBR_），本模块严格以代码的 MBR_/MKT_/BEHAV_ 为准。",
    indent=True,
)
doc.para(
    "偏差影响评估：范围类偏差（储值/行为并入、表前缀）不影响业务正确性，但需同步更新需求与设计文档的数据字典"
    "与 ER 图；积分规则类偏差（倍率未放大、等级即时升级）会直接影响会员到手积分与等级跃迁时点，建议联调前与"
    "业务方确认；券退款与幂等类偏差（按布尔判退款、verify 非幂等、状态 4 未用）涉及资金与资损边界，应以代码"
    "现状在接口契约中回填说明，避免消费方误用；跨域降级（订单域注销校验/RFM 未接入）属已知 TODO，接入 fci-oms "
    "后需补齐注销前置校验与订单统计两个 Feign 调用。上述评估用于指导后续迭代，不改变本文“以代码为准”的结论。",
    indent=True,
)

# ============================================================
# 5 类图与数据模型
# ============================================================
doc.h1("5  类图与数据模型")
doc.h2("5.1  领域类图说明")
doc.para(
    "领域类图见图 3-10。实体层共 14 个类，均以 MyBatis-Plus 注解映射：13 张 crm_ 业务表 + 1 张无前缀的 "
    "t_trade_event_consume（MQ 消费幂等表）。实体普遍带 is_deleted 逻辑删除（crm_points_record 与 "
    "crm_member_balance_record 为只增流水，无 update_time/is_deleted；t_trade_event_consume 也无逻辑删除）。"
    "服务层为 5 个接口并各对应一个 Impl；控制层有 6 个 Controller（Member、MemberBalance、Coupon、Marketing、"
    "Behavior 为管理端，InnerCrm 为内部接口）。实体间关系：Member 为聚合根，1:N 关联 PointsRecord、"
    "MemberBalanceRecord、MemberCoupon、MemberTag、BehaviorEvent、BehaviorConsent，1:1 关联 MemberBalance，"
    "N:1 关联 MemberLevelConfig；Coupon 1:N MemberCoupon；Tag 1:N MemberTag；OutreachTask 1:N OutreachReceipt，"
    "并可选 N:1 Tag/Coupon。",
    indent=True,
)
doc.h2("5.2  数据表清单（13 张 crm_ 表 + 1 张 MQ 表）")
doc.para(
    "库为 fci_retail 或独立 fci_crm；DDL 权威文件见 docs/ddl/fci_crm.sql、fci_crm_behavior.sql、"
    "fci_crm_member_balance.sql。下表列出全部表及关键唯一键/外键说明。",
    indent=True,
)
ddl_rows = [
    ["1", "crm_member", "会员档案", "uk_member_phone / uk_member_member_no；level_code 外键→crm_member_level_config"],
    ["2", "crm_member_level_config", "会员等级配置", "uk_member_level_config_level_code(level_code)"],
    ["3", "crm_points_record", "积分流水（事实表）", "fk_points_record_member_id；idx_points_ref(ref_no)"],
    ["4", "crm_member_balance", "会员储值账户", "uk_balance_member(member_id)；version 乐观锁"],
    ["5", "crm_member_balance_record", "会员储值流水", "uk_balance_record_idem(member_id,change_type,ref_no)"],
    ["6", "crm_coupon", "优惠券模板", "uk_coupon_coupon_no(coupon_no)；issued_num/used_num 计数"],
    ["7", "crm_member_coupon", "会员持券实例（会员-券中间表）", "uk_member_coupon_coupon_code；fk member_id/coupon_id"],
    ["8", "crm_tag", "画像标签定义", "uk_tag_tag_code(tag_code)"],
    ["9", "crm_member_tag", "会员标签快照（每日一阵列）", "uk_member_tag(member_id,tag_id,calc_date)"],
    ["10", "crm_outreach_task", "触达任务", "uk_outreach_task_task_no；fk tag_id/coupon_id"],
    ["11", "crm_outreach_receipt", "触达回执与转化", "idx_receipt_task(task_id,send_status)；fk task_id/member_id"],
    ["12", "crm_behavior_event", "用户行为事件", "uk_behavior_idempotent(idempotent_key)"],
    ["13", "crm_behavior_consent", "用户行为授权留痕", "uk_consent_idempotent(idempotent_key) 可空"],
    ["附", "t_trade_event_consume", "交易事件消费幂等（无 crm_ 前缀）", "(event_id,consumer) 去重；consume_status 0/1/2"],
]
doc.table(["#", "表名", "中文", "关键唯一键 / 外键 / 说明"], ddl_rows,
          widths=[0.4, 1.85, 1.6, 2.55], font_size=8)
doc.para(
    "审计与并发要点：crm_member 的 points_balance 是缓存、crm_points_record 是事实，二者以 CAS 对齐；"
    "crm_member_balance 的 balance 是账户事实快照、crm_member_balance_record 是流水明细，以 version 乐观锁与"
    "(member_id,change_type,ref_no) 唯一键保证幂等；crm_coupon 的 issued_num/used_num 为计数冗余，发券/核销时"
    "以 SQL 自增/自减维护。",
    indent=True,
)
doc.h2("5.3  数据一致性与口径")
doc.para(
    "积分与储值均遵循“流水是事实、余额是缓存”的口径：crm_points_record、crm_member_balance_record 记录 before/"
    "after 成对快照，理论上可由流水全量重算余额；当缓存与流水不一致时应以流水为准并触发对账告警，禁止用余额"
    "反向覆盖流水。券模板（crm_coupon）与持券实例（crm_member_coupon）分层：模板只存一份面额、门槛与叠加声明，"
    "实例保存券码、领取渠道、生效起止快照与核销订单，会员与券的 M:N 关系由实例表承担。触达任务与回执为 1:N，"
    "回执按 (taskId,memberId) 唯一，发送/到达/点击/转化/成本等统计口径全部由回执聚合得出。标签按 "
    "(memberId,tagId,calcDate) 每日一阵列快照，圈选取最新 calc_date，保证历史可追溯且不相互覆盖。",
    indent=True,
)

# ============================================================
# 6 接口与错误码对照
# ============================================================
doc.h1("6  接口与错误码对照")
doc.h2("6.1  动作端点（REST，管理端与会员端）")
act_rows = [
    ["1", "POST", "/members", "MemberServiceImpl.register", "MBR_002(幂等不抛)/MBR_005"],
    ["2", "GET", "/members/{id}", "MemberServiceImpl.getMember", "MBR_001"],
    ["3", "GET", "/members/by-phone", "MemberServiceImpl.getByPhone", "MBR_001"],
    ["4", "GET", "/members", "MemberServiceImpl.pageMembers", "—"],
    ["5", "PUT", "/members/{id}", "MemberServiceImpl.updateMember", "MBR_001/MBR_005"],
    ["6", "POST", "/members/{id}/cancel", "MemberServiceImpl.cancelMember", "MBR_004"],
    ["7", "POST", "/members/{id}/points", "MemberServiceImpl.changePoints", "MBR_001/003/005"],
    ["8", "GET", "/members/{id}/points", "MemberServiceImpl.pagePoints", "MBR_001"],
    ["9", "GET", "/members/{id}/snapshot、/level、/asset、/levels", "MemberServiceImpl.snapshot/getMemberLevel/getAsset/listLevels", "MBR_001"],
    ["10", "POST/GET", "/members/{id}/balance/recharge、/balance、/balance/records、/balance/pay、/balance/refund", "MemberBalanceServiceImpl.recharge/getBalance/pageRecords/pay/refund", "MBR_003/005、COMMON_400/409"],
    ["11", "POST/PUT/GET", "/coupons、/coupons/{id}、/coupons/{id}/stop、/coupons(member-coupons)、:usable", "CouponServiceImpl.createTemplate/updateTemplate/getTemplate/stopTemplate/pageTemplates/pageMemberCoupons/listUsable", "MKT_001/006"],
    ["12", "POST", "/coupons/{id}/issue", "CouponServiceImpl.issue", "MKT_006/007/008"],
    ["13", "POST", "/coupons/verify、/confirm、/rollback", "CouponServiceImpl.verify/confirmUse/rollback", "MKT_001~006/009"],
    ["14", "POST/GET", "/tags、/tags/assign、/crowd/preview、/marketing/crowds:build、/marketing/tags:refresh", "MarketingServiceImpl.createTag/pageTags/assignTags/previewCrowd/buildCrowd/refreshTags", "MKT_001"],
    ["15", "POST/GET", "/outreach-tasks、/{id}、/{id}/start、/{id}/finish、/{id}/stats", "MarketingServiceImpl.createTask/pageTasks/getTask/startTask/finishTask/taskStats", "MKT_001/006"],
    ["16", "POST/GET", "/behavior/events、/behavior/dataset、/behavior/consent", "BehaviorEventServiceImpl.report/pageEvents/dataset/applyConsent", "BEHAV_001/004/005"],
]
doc.table(["#", "方法", "路径", "对应 Service 方法", "主要错误码"], act_rows,
          widths=[0.35, 0.55, 2.55, 2.0, 0.95], font_size=7.5)

doc.h2("6.2  内部 Feign 端点（/inner/crm/**）与管理端 CRUD 补充")
doc.para(
    "对外契约声明于 fci-crm-api 的 RemoteCrmService，服务端实现于 InnerCrmController，均由 InnerAuthFilter "
    "校验内部签名与 nonce，不走 @PreAuthorize，网关不暴露该前缀。管理端资源 CRUD（会员、储值、券模板、标签、"
    "触达任务）已在上表动作端点列出，此处补充内部 Feign 端点。",
    indent=True,
)
inner_rows = [
    ["GET", "/inner/crm/members/{id}/snapshot", "MemberServiceImpl.snapshot（id=0 返回散客快照）", "MemberSnapshotVO"],
    ["GET", "/inner/crm/members/by-phone/snapshot", "MemberServiceImpl.snapshot(getByPhone(phone).id)", "MemberSnapshotVO"],
    ["POST", "/inner/crm/members/{id}/points", "MemberServiceImpl.changePoints（幂等 source+changeType+refNo）", "PointsRecordVO"],
    ["POST", "/inner/crm/coupons/issue", "CouponServiceImpl.issue（返回首个实例）", "MemberCouponVO"],
    ["POST", "/inner/crm/coupons/verify", "CouponServiceImpl.verify（0→1）", "CouponVerifyVO"],
    ["POST", "/inner/crm/coupons/verify-by-instance", "CouponServiceImpl.verifyByInstance（按 memberCouponId）", "CouponVerifyVO"],
    ["POST", "/inner/crm/coupons/confirm", "CouponServiceImpl.confirmUse（1→2 幂等）", "MemberCouponVO"],
    ["POST", "/inner/crm/coupons/confirm-by-instance", "CouponServiceImpl.confirmUseByInstance（按实例）", "MemberCouponVO"],
    ["POST", "/inner/crm/coupons/rollback", "CouponServiceImpl.rollback（部分退款 MKT_009）", "MemberCouponVO"],
    ["POST", "/inner/crm/outreach/receipt", "MarketingServiceImpl.reportReceipt（回执 upsert）", "Void"],
]
doc.table(["方法", "路径", "实现方法", "出参"], inner_rows,
          widths=[0.55, 2.55, 2.55, 0.75], font_size=7.5)

doc.h2("6.3  错误码逐条真实触发点")
doc.para(
    "本模块错误码沿用《91_错误码字典》的 MBR_/MKT_ 口径（另新增行为采集 BEHAV_ 码），以 CrmErrors 常量集中"
    "维护、BizException 抛出。下表逐条列出真实触发点（类.方法），并注明定义未使用或语义偏移之处。",
    indent=True,
)
err_rows = [
    ["MBR_001", "会员不存在", "MemberServiceImpl.requireMember/getByPhone；MemberBalanceServiceImpl.requireMemberExists/reload"],
    ["MBR_002", "手机号已注册", "CrmErrors 已定义但代码未抛出——register 命中已存在手机号时幂等返回，不报错"],
    ["MBR_003", "积分/储值余额不足（语义复用）", "changePoints（变动为0/after<0/并发0行）；MemberBalanceServiceImpl.pay（无账户/扣减为负）"],
    ["MBR_004", "账户资产未清退", "cancelMember（积分>0 或 存在未使用/使用中券）"],
    ["MBR_005", "会员已冻结或注销", "updateMember/changePoints；MemberBalanceServiceImpl.requireActiveMember"],
    ["MKT_001", "券不存在 / 模板校验 / 人群校验", "requireCoupon/requireMemberCoupon/validateTemplate；MarketingServiceImpl.createTask/assignTags"],
    ["MKT_002", "优惠券已过期", "CouponServiceImpl.doVerify（validTo<now）"],
    ["MKT_003", "不满足使用门槛", "CouponServiceImpl.doVerify（orderAmount<thresholdAmount）"],
    ["MKT_004", "与活动互斥", "CouponServiceImpl.doVerify（stackable=0 且 promoApplied=true）"],
    ["MKT_005", "渠道不适用", "CouponServiceImpl.doVerify（channel 不在 channelLimit）"],
    ["MKT_006", "券状态异常", "doVerify/confirmUse/confirmUseByInstance/rollback/updateTemplate/startTask/finishTask"],
    ["MKT_007", "超过限领张数", "CouponServiceImpl.issue（owned>=perMemberLimit）"],
    ["MKT_008", "券已发完", "CouponServiceImpl.issue（issuedNum>=totalNum）"],
    ["MKT_009", "部分退款不退券", "CouponServiceImpl.rollback（fullRefund 非真）"],
    ["BEHAV_001", "事件类型非法", "BehaviorEventServiceImpl.normalizeEventType"],
    ["BEHAV_004", "幂等键冲突", "BehaviorEventServiceImpl.report（插入 DuplicateKeyException 且复查仍无记录）"],
    ["BEHAV_005", "授权状态非法", "BehaviorEventServiceImpl.applyConsent（非授权/撤回）"],
]
doc.table(["错误码", "含义", "真实触发点（类.方法）"], err_rows,
          widths=[0.95, 1.95, 3.5], font_size=7.8)
doc.para(
    "补充说明：①任务口径中的“CRM_ 错误码”实际对应代码的 MBR_ 前缀（会员）——历史《接口契约》按子系统简称 CRM "
    "指代会员，但错误码字典码段采用 MBR_，代码严格沿用 MBR_，本表以代码为准；②储值余额不足未单设码值，"
    "复用 MBR_003，语义上偏向“积分余额不足”，属可优化的语义偏移；③BEHAV_ 前缀在 91_错误码字典码段表中未列，"
    "因行为采集在需求中属 BEHAV 子系统，本模块并入后新增该前缀；④MBR_002 定义未用，注册以手机号幂等返回已存在"
    "会员（与 MemberService.md 的幂等性一致，但与 92_REST 一览标注的 MBR_002 不符）。",
    indent=True,
)
doc.h2("6.4  接口约定与幂等")
doc.para(
    "所有 REST 写接口返回统一 ApiResult 包装（{code,message,traceId,data}），分页返回 PageResult，金额一律使用 "
    "BigDecimal 并以两位小数计；管理端接口以 @PreAuthorize 绑定权限码，内部接口以 /inner/crm 前缀加内部签名过滤"
    "保护。幂等约定按业务键落实：会员注册以 phone 幂等、积分以 source+changeType+refNo 幂等、储值以 member_id+"
    "change_type+ref_no 幂等、券确认与退券以 status 幂等、交易事件以 event_id+consumer 幂等。需要特别强调：券 "
    "verify（0→1 锁定）在设计上并非幂等——重复校验会因 status 已为 1 而抛 MKT_006，这与接口契约“重复返回首次"
    "结果”的口径存在偏差，业务方应在首次校验后以 confirm 完成，或在超时后走退券释放，避免对同一券重复校验。",
    indent=True,
)

doc.save(OUT)
print("DONE:", OUT, os.path.getsize(OUT))