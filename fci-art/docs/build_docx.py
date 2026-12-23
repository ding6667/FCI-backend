# -*- coding: utf-8 -*-
"""生成《模块设计.docx》—— fci-art 商品与定价域（M01）。

统一模板：tools/module_doc_template.py（正文/标题/表头黑灰白，无蓝色）。
所有图与结论严格依据 fci-art-core 现有代码，以代码为准。
"""
import os
import sys

sys.path.insert(0, r"E:/AAAmy/system-design/tools")
from module_doc_template import ModuleDoc

BASE = r"E:/AAAmy/system-design/项目文件夹/fci-backend/fci-art"
IMG = os.path.join(BASE, "docs", "图")
OUT = os.path.join(BASE, "模块设计.docx")


def fig(name):
    return os.path.join(IMG, name)


doc = ModuleDoc(
    "智慧零售全链路BI系统 · fci-art 商品与定价域 模块设计说明书",
    "模块 M01 ｜ 服务 fci-art ｜ 商品与定价（ART）｜ 端口 9500",
    [
        "代码基线：fci-art-core（com.fci.art）",
        "文档口径：以代码为准，与权威设计文档一致性核对后修订",
        "数据库：fci_retail ｜ 表前缀：art_（12 张表）｜ Feign 服务名：fci-art",
        "生成日期：2026-12-23",
    ],
)

# =====================================================================
# 1 模块概述与范围
# =====================================================================
doc.h1("1  模块概述与范围")
doc.para(
    "fci-art（商品与定价域，模块代号 M01，指导书口径 ART）是智慧零售全链路 BI 系统的商品主数据与价格中台，"
    "对外承担“全店唯一商品数据源”与“全系统唯一计价出口”两项核心职责。模块以 Spring Cloud 微服务形态交付，"
    "采用 Maven 多模块拆分：fci-art-api 仅承载对外 Feign 契约（RemoteArtService 及 SkuInfoVO、PriceCalcResultVO、"
    "GradeStandardVO），fci-art-core 承载控制器、服务、仓储与实体实现。技术栈为 Spring Boot 3.x + Spring Data JPA + "
    "MySQL（库 fci_retail）+ Nacos 注册与配置 + OpenFeign，JDK 17；服务名 fci-art，监听端口 9500，"
    "统一响应壳为 ApiResult（成功 code=\"0\"），统一业务异常为 BizException。",
    indent=True,
)
doc.para(
    "数据层本域共 12 张表，统一以 art_ 为前缀（相对原设计文档 t_ 前缀做了模块化命名）：分类 art_category、品牌 art_brand、"
    "商品 SPU art_product、商品 SKU art_sku、价格方案 art_price_plan、促销活动 art_promotion、陈列位 art_shelf_position、"
    "果切配方主表 art_recipe、配方原料明细 art_recipe_item、礼盒组合主表 art_combo、组合明细与拆价 art_combo_item、"
    "档案变更追溯 art_change_log。其中 art_category、art_brand、art_product、art_sku、art_price_plan、art_promotion、"
    "art_shelf_position 为设计文档已规划的 7 张核心表，后 5 张为代码为承接 REQ-PROD-007（加工品与组合装）与 "
    "REQ-PROD-008（档案变更追溯）扩展落地的表。",
    indent=True,
)
doc.para(
    "业务范围（以代码为准）：①商品分类——自关联多级树（save 时按父节点 levelNo+1 计算层级，上限 4 级），写入物化路径 path，"
    "支持停用保护（有子分类或有商品不得停用）、临期阈值 nearExpiryDays（BR-13，供 STK/PUR 引用）；②品牌建档——名称唯一、"
    "自有品牌标记、供应商逻辑外键（校验 TODO(PUR)）；③商品 SPU 四态状态机——草稿/在库/销售中/已下架，含入库、上架、下架动作；"
    "④SKU 档案与上下架——SKU 编码规则（FRUIT+品类码+商品ID+序号）、条码唯一、BR-14 成本保护线、散称计量与皮重、售价与会员价，"
    "SKU 独立四态流转；⑤价格方案——四类价格（门店标价/会员价/活动价/临期折价）+ priority 取价；⑥calcPrice 计价——"
    "生效方案按优先级取一，未命中回落会员价/标准售价；⑦促销活动——草稿/待开始/进行中/已结束/已终止；⑧陈列位——绑定/解绑/停用；"
    "⑨果切配方——原料占比与损耗率整体替换；⑩礼盒组合与拆价——BY_PRICE/BY_QTY/FIXED 三种拆价规则，尾差归末项；⑪档案变更追溯。",
    indent=True,
)
doc.para(
    "不在本模块范围（严格不设计非本模块业务）：电子秤等硬件驱动、第三方支付清结算、库存批次台账与锁定（属 fci-stk）、"
    "会员等级折扣与券核销（属 fci-crm）、供应商资质校验（属 fci-pur）、门店营业/排班（属 fci-store）、渠道目录同步（属 fci-omp）。"
    "价格写入只落在本域 art_price_plan 与 art_sku 兜底字段，绝不越界直写他域数据表；跨域能力一律以接口契约对接或 TODO 降级，"
    "不臆造未实现功能。",
    indent=True,
)
doc.para(
    "跨域依赖（两个方向）：对外提供——RemoteArtService 暴露 getSku（/inner/art/sku/{skuId}）、getNearExpiryDays"
    "（/inner/art/categories/{categoryId}/near-expiry-days）、listGradeStandards（/inner/art/grade-standards）、"
    "calcPrice（/inner/art/price/calc）、listSellable（/inner/art/skus/sellable），消费方为 OMS 计价、STK 临期阈值、"
    "PUR 验收入库定级、OMP 线上可售目录、STORE 价差判定；对内消费——仅接入 fci-employee 的 RemoteEmployeeService."
    "checkApproved(approvalNo) 与 getApprovalByNo(approvalNo)，用于临期改价的审批通过与审批单解析（BR-07）。"
    "对 fci-pur / fci-stk / fci-store 的调用当前仅为代码内 TODO 注释占位，fci-art-core 的 pom 仅声明 fci-employee-api 依赖，"
    "未启用对这些模块的 Feign。",
    indent=True,
)
doc.para(
    "设计原则与业务规则落点：本域坚持“商品与价格唯一数据源、计价唯一出口、跨域只读或降级”三条底线。业务规则映射到代码："
    "BR-01（金额单点舍入）由 PricingServiceImpl.roundAmount 统一实现（BigDecimal.setScale(2, HALF_UP)）；BR-02（散称净重=毛重-皮重）"
    "由 art_sku 的 weighType/tareWeight 承载，供他域称重换算；BR-04/BR-05（价格优先级、阶梯折价取档）由 art_price_plan 的 "
    "priceType/priority/effect_start/effect_end 与 calcPrice 的排序取一实现；BR-06（叠加互斥）由 stackable 字段预留；"
    "BR-14（成本保护线）贯穿 SKU 建档、价格方案保存、临期折价三处；BR-28（编码唯一）由 art_product/art_sku 的唯一键与 save 前置判重共同保证。"
    "所有金额一律 BigDecimal，禁止 double 参与。",
    indent=True,
)
doc.para(
    "运行形态与非功能：服务经 Nacos 完成注册与配置（namespace fci-dev），数据源指向 MySQL 库 fci_retail、JPA ddl-auto=none 且 "
    "open-in-view=false，Redis 用于缓存与会话；actuator 暴露 health/info/metrics/prometheus 便于运维观测，springdoc 提供 "
    "/swagger-ui.html 在线接口文档。内部接口 /inner/art/** 由 fci-security 统一签名头（X-Inner-Service/Ts/Nonce/Sig，secret=fci.inner.secret）"
    "保护，管理端接口以 @PreAuthorize 权限点（如 art:product:manage、art:price:view）做方法级鉴权。这一运行形态决定了本模块不承担"
    "网关路由与统一鉴权职责，仅做业务编排与降级。",
    indent=True,
)
doc.para(
    "数据规模与性能取舍：商品与价格属读多写少的主数据，art_sku 与 art_price_plan 随 SKU 数增长较快，代码已按 sku_code 前缀品类码与 "
    "(sku_id,store_id,effect_start,effect_end) 建索引支撑按品类分页与按门店时点取价；api-contract.md 亦预留了 art_sku/art_price_plan "
    "单表超千万行后按 category_id、sku_id 哈希 16 分表的策略（现阶段不实现）。计价 calcPrice 为纯内存计算加一次生效方案查询，未引入额外缓存，"
    "靠索引保证 P95；如需应对促销峰值，可在后续对生效价格清单做本地缓存实现“开班下发、离线可用”，但当前代码未实现该缓存，故不在此臆测。",
    indent=True,
)

# =====================================================================
# 2 主要业务清单
# =====================================================================
doc.h1("2  主要业务清单")
doc.para(
    "下表汇总本模块主要业务、入口 Controller（真实 @RequestMapping 路径）、核心 Service 方法、核心表与主要错误码，"
    "作为第 3 章设计图的索引。错误码列以代码 ArtConstants 的真实语义为准（与权威错误码字典的语义偏差见第 4 章核对表）。",
    indent=True,
)
doc.table(
    ["业务", "入口 Controller / 路径", "核心 Service 方法", "核心表", "主要错误码"],
    [
        ["分类目录管理", "CategoryController /categories、/{id}、/search、/{id}/disable、/{id}/near-expiry-days",
         "CategoryServiceImpl.save/getById/listChildren/listByKeyword/nearExpiryDays/disable", "art_category",
         "ART_001 编码重复、ART_002 分类树非法、COMMON_404/409"],
        ["品牌管理", "BrandController /brands、/{id}",
         "BrandServiceImpl.save/getById/list", "art_brand", "COMMON_409 名称重复、COMMON_404"],
        ["商品 SPU 四态", "ProductController /products、/{id}、/{id}/on-stock、/{id}/on-shelf、/{id}/off-shelf",
         "ProductServiceImpl.save/getById/list/onStock/onShelf/offShelf", "art_product、art_change_log",
         "ART_003 编码重复、ART_004 状态非法、COMMON_404/409"],
        ["SKU 档案与上下架", "SkuController /skus、/{id}、/{id}/on-shelf、/{id}/off-shelf",
         "SkuServiceImpl.save/getById/listByProduct/listByCategory/onShelf/offShelf/isSellable", "art_sku",
         "ART_005 编码/条码重复、ART_006 低于成本、ART_004 状态非法"],
        ["价格方案", "PricePlanController /price-plans、/{id}、/{id}/disable、/calc",
         "PricePlanServiceImpl.save/getById/listBySku/disable/calcPrice", "art_price_plan",
         "ART_006 低于成本、ART_007 时段非法、COMMON_401/404"],
        ["定价出口", "PricingController /prices/calc、/effective、/near-expiry-discount、/cost-protection、/round",
         "PricingServiceImpl.listEffectivePrice/applyNearExpiryDiscount/checkCostProtection/roundAmount；计价委托 PricePlanServiceImpl.calcPrice",
         "art_price_plan、art_sku", "ART_006/ART_007、APR_001 审批未通过、COMMON_400"],
        ["促销活动", "PromotionController /promotions、/{id}/start、/{id}/stop",
         "PromotionServiceImpl.save/getById/list/start/stop", "art_promotion",
         "ART_009 状态非法、COMMON_400/404/409"],
        ["陈列位", "ShelfPositionController /shelf-positions、/{id}/bind、/{id}/unbind、/{id}/disable",
         "ShelfPositionServiceImpl.save/getById/listByStore/bindSku/unbind/disable", "art_shelf_position",
         "ART_010 编码重复、COMMON_404/409"],
        ["果切配方", "ProcessedGoodsController /processed-goods/recipes、/{id}、/{id}/disable",
         "RecipeServiceImpl.save/getById/listByOutputSku/disable", "art_recipe、art_recipe_item",
         "COMMON_400（占比/损耗率/编号）、COMMON_404"],
        ["礼盒组合与拆价", "ComboController /combos、/{id}、/{id}/split-price",
         "ComboServiceImpl.save/getById/listByComboSku/splitPrice", "art_combo、art_combo_item",
         "COMMON_400（规则/权重/总价）、COMMON_404"],
        ["档案变更追溯", "ChangeLogController /change-logs",
         "ArtChangeLogServiceImpl.record/recordDiff/query", "art_change_log", "—（只读查询）"],
        ["内部接口", "InnerArtController /inner/art/**（sku、near-expiry-days、grade-standards、price/calc、skus/sellable）",
         "SkuServiceImpl.listSellable、PricePlanServiceImpl.calcPrice、CategoryRepository/ProductRepository/SkuRepository 直查",
         "art_sku、art_product、art_category、art_price_plan", "查不到 data=null，不抛 4xx 降级"],
    ],
    widths=[1.0, 2.15, 2.35, 1.15, 1.35],
)
doc.para(
    "上表入口均以代码 @RequestMapping 为准；“主要错误码”列取代码 ArtConstants 的真实码值语义，而非错误码字典语义（二者对照见第 4 章）。"
    "所有控制器返回 ApiResult 响应壳，分页结果用 Spring Data Page 包装；写操作权限点集中在 art:*:manage，读操作集中在 art:*:view，"
    "内部接口不设 @PreAuthorize 而以签名头校验。业务按“档案类（分类/品牌/商品/SKU）→ 价格类（价格方案/定价出口）→ 运营类"
    "（促销/陈列/配方/组合）→ 追溯类（变更日志）”四组划分，前两组为其它模块强依赖的主数据与计价底座。",
    indent=True,
)

# =====================================================================
# 3 各业务设计图与说明
# =====================================================================
doc.h1("3  各业务设计图与说明")
doc.para(
    "本章按业务逐一给出设计图，图表均严格依据 fci-art-core 现有代码绘制，只画代码真实存在的分支、状态与调用；"
    "未实现或跨域降级的能力仅在文字与第 4 章核对表中说明，不在图中臆造。图后文字点明关键流程、分支、状态与边界，"
    "并引用真实类名.方法名。",
    indent=True,
)

doc.h2("3.1  商品与定价域系统用例图")
doc.figure(
    fig("01_商品定价域用例图.png"),
    "图 3-1  商品与定价域系统用例图",
    [
        "按代码中的控制器与方法梳理四类参与者：商品运营/采购专员（分类、品牌、SPU、SKU 建档）、门店店长（SKU 上下架、陈列位绑定解绑）、"
        "总部运营/定价管理员（价格方案、生效价格清单、临期阶梯折价、促销、果切配方、礼盒组合、变更追溯）、其他微服务（经 /inner/art/** 调用 "
        "calcPrice、生效价格清单、成本保护线、内部 Feign 查询）。",
        "用例与控制器映射：分类目录对应 CategoryController、品牌对应 BrandController、商品 SPU 四态对应 ProductController 的 save/onStock/onShelf/offShelf、"
        "SKU 对应 SkuController、价格方案对应 PricePlanController、定价出口对应 PricingController、促销对应 PromotionController、"
        "陈列位对应 ShelfPositionController、配方对应 ProcessedGoodsController、礼盒对应 ComboController、变更追溯对应 ChangeLogController、"
        "内部查询对应 InnerArtController。",
        "图中 <<include>> 体现两个真实约束：SKU 上架前要求所属商品处于销售中（SkuServiceImpl.onShelf 校验 product.status=2）；"
        "临期折价与 calcPrice 均调用成本保护线判定（checkCostProtection），保证折后价/成交价不低于成本。",
    ],
)
doc.para(
    "用例与权限说明：图中用例不区分读写权限细节，实际每个用例背后由 @PreAuthorize 权限点控制，如分类/品牌的 manage 与 view、"
    "价格的 price:manage 与 price:view、陈列位 shelf:manage 等；商品运营与总部运营在权限上可能重叠，图仅以主责参与者绘制。"
    "内部 Feign 查询（calcPrice、listSellable、getSku 等）不面向人工操作，而由 OMS/PUR/STK/OMP 在业务链路中自动调用，"
    "是本模块被依赖最频繁的入口。",
    indent=True,
)

doc.h2("3.2  商品 SPU / SKU 四态状态机")
doc.figure(
    fig("02_商品SKU四态状态机.png"),
    "图 3-2  商品 SPU / SKU 四态状态机",
    [
        "状态取值来自 ArtConstants：0-草稿 STATUS_DRAFT、1-在库 STATUS_IN_STOCK、2-销售中 STATUS_ON_SALE、3-已下架 STATUS_OFF_SHELF。"
        "ProductServiceImpl.save 新建时若入参 status 为空则缺省 0-草稿；onStock 仅允许草稿→在库；onShelf 允许在库或已下架→销售中；"
        "offShelf 仅允许销售中→已下架；任何不满足前置的迁移抛 ART_004。",
        "SKU 侧为独立流转（SkuServiceImpl）：onShelf 额外要求所属商品 status=2 销售中，且 SKU 自身须为在库或已下架，否则抛 ART_004；"
        "offShelf 仅允许 SKU 销售中→已下架。以代码为准须注意：代码没有设计文档需求描述中的“待上架”态，录入落 0-草稿，"
        "入库才进 1-在库；且 SPU 与 SKU 各自维护状态，并非需求 7 节设想的“SPU 状态由 SKU 聚合”。",
    ],
)
doc.para(
    "状态与并发边界：代码未引入乐观锁版本号，save/onStock/onShelf/offShelf 采用“查-改-存”模式，并发下存在后写覆盖的窗口；"
    "对四态迁移的合法性校验是“最终态校验”而非“事件溯源”，因此一次非法跳转（如草稿直接上架）会被 ART_004 显式拒绝，"
    "但并发两笔合法迁移可能互相覆盖。以代码为准，状态机是单一 status 字段的离散取值，不含独立迁移历史表，历史追溯依赖 "
    "art_change_log 记录商品与价格字段差异（SKU 状态变更当前未写入变更日志）。",
    indent=True,
)

doc.h2("3.3  SKU 建档与 BR-14 成本保护线时序")
doc.figure(
    fig("03_SKU建档与成本保护线时序图.png"),
    "图 3-3  SKU 建档与成本保护线时序图",
    [
        "SkuServiceImpl.save 主链：先按 productId 查商品（不存在抛 COMMON_404）；skuCode 为空时按“FRUIT+品类码-商品ID-序号”生成，"
        "其中品类码取商品的 categoryId 对应 TCategory.categoryCode，序号取 countByProductId+1；随后 findBySkuCode 判重、非空 barcode 时 "
        "findByBarcode 判重，命中他人记录均抛 ART_005。",
        "成本保护线（BR-14）：以 costPrice（空按 0）为基准，若标准售价 price 小于成本价则抛 ART_006；会员价非空且小于成本价同样抛 ART_006。"
        "边界：本条校验只比较入参传入的 costPrice，不做批次成本核对；保存时 status 缺省 0-草稿、weighType 缺省 1-散称、onlineFlag 缺省 1。",
    ],
)
doc.para(
    "编码规则与唯一性说明：SKU 自动编码“FRUIT+品类码-商品ID-序号”中序号取该商品现有 SKU 数+1，理论上并发建档可能产生相同候选编码，"
    "但最终由 uk_sku_sku_code 唯一键兜底、save 前置 findBySkuCode 判重先行拦截。条码为店内自打码与厂商码共用的全局唯一字段，"
    "uk_sku_barcode 保证不重复；判重逻辑对“更新自身”做了排除（existing.id 与 cmd.id 比较），避免修改时误报 ART_005。"
    "成本价缺省为 0，从而新档未填成本时成本保护线不会误拦，但也意味着“未维护成本”的 SKU 缺少真实成本约束，属数据治理层面的已知前提。",
    indent=True,
)

doc.h2("3.4  calcPrice 商品计价时序")
doc.figure(
    fig("04_calcPrice计价时序图.png"),
    "图 3-4  calcPrice 商品计价时序图",
    [
        "PricePlanServiceImpl.calcPrice(skuId, storeId, qty, memberId) 主链：查 SKU（不存在抛 COMMON_404），初始化 unitPrice=originPrice=sku.price、"
        "discountType=0、sellable=(sku.status==2)；再查商品，若 SKU 在售但商品非销售中则 sellable=false；若最终不可售抛 ART_008。",
        "取价：按 (skuId, storeIds=[sid,0], effectStart<=now<=effectEnd) 查生效方案，过滤 status=1 生效、过滤“非会员价或 memberId 非空”、"
        "过滤 storeId 精确命中或 0-全店，按 priority 升序；有候选则取第一条并回填 unitPrice/priceType/pricePlanId/promoId；"
        "无候选但 memberId 非空且 sku.memberPrice 非空则取会员价（discountType=2）；否则保持标准售价兜底。",
        "边界与 TODO（以代码为准）：形参 qty 仅接收，calcPrice 不计算行金额；会员等级折扣实时折算依赖 CRM（TODO(CRM 会员域)）未实现；"
        "临期折价批次余量/效期校验依赖 STK（TODO(STK 库存域)）未实现；契约要求的“同优先级多命中抛 ART_010”在代码中未实现（代码只取第一条）。",
    ],
)
doc.para(
    "计价规则与优先级语义（以代码为准）：calcPrice 属只读计算，不写任何表。取价优先级由 art_price_plan.priority 数值小者先；同一 SKU 可同时"
    "存在门店价（storeId=具体门店）与全店价（storeId=0），具体门店优先、全店作为兜底。会员价方案（priceType=2）仅在 memberId 非空时参与候选，"
    "散客不命中；当无任何生效方案时依次回落 SKU 会员价（memberId 非空且值非空）与标准售价，故标准售价缺失情形不会发生（art_sku.price 有非空约束）。"
    "需特别说明：契约要求的“券、满减、会员等级折扣”叠加与“同优先级冲突报错”在代码中尚未实现，属已识别缺口，图中不作虚构。",
    indent=True,
)

doc.h2("3.5  临期阶梯折价与审批时序")
doc.figure(
    fig("05_临期阶梯折价与审批时序图.png"),
    "图 3-5  临期阶梯折价与审批时序图",
    [
        "PricingServiceImpl.applyNearExpiryDiscount(batchId, rate, approvalId, approvalNo)：batchId 为空抛 COMMON_400；validateRate 要求 0<rate<1，"
        "否则 COMMON_400；随后 resolveApprovalId 解析审批——approvalId 非空时调 RemoteEmployeeService.checkApproved，显式返回 false 抛 APR_001、"
        "调用异常则降级放行；approvalNo 非空时调 getApprovalByNo，brief 为空或 approveResult!=1 抛 APR_001；两者都未提供直接抛 APR_001。",
        "取得审批后按 batchId 查价格方案，为空抛 ART_007（此处语义是“批次未关联价格方案，无法确定 SKU/门店”，与错误码字典的 ART_007“无生效价格”不同）；"
        "选非临期方案作模板，算折后价 discounted=roundAmount(sku.price*rate)，若低于成本保护线抛 ART_006（改走报损）。",
        "幂等与降级：批次已有 price_type=4 方案则更新而非追加；批次 status→2-折价中 属 STK 域，本方法不写跨域数据（降级仅记录价格方案）。"
        "另注意代码相对契约新增 approvalNo 入参，支持以审批单号解析。",
    ],
)

doc.h2("3.6  商品 SPU / SKU 上下架活动图")
doc.figure(
    fig("06_商品SPU与SKU上下架活动图.png"),
    "图 3-6  商品 SPU / SKU 上下架活动图",
    [
        "按动作类型分支：SPU onStock 校验商品存在与 status=0 草稿后置 1-在库；SPU onShelf 校验 status∈{在库,已下架} 后置 2-销售中；"
        "SPU offShelf 校验 status=2 销售中后置 3-已下架（reason 仅入参，未落库）；SKU onShelf 校验所属商品在售且 SKU∈{在库,已下架} 后置 2；"
        "SKU offShelf 校验 SKU status=2 后置 3。分支不满足均抛 ART_004。",
        "以代码为准的边界：上架未校验 food_cert_flag（BR-09 食安必填）、未校验批次可用量、未触发渠道同步 ChannelSync、未写 operation_log；"
        "下架未处理在途订单、未解绑陈列位、未联动批次停售。这些契约副作用均未实现，图中如实标注，不做超出代码的设计。",
    ],
)
doc.para(
    "上下架设计取舍：代码将“状态位迁移”与“跨域副作用”解耦，控制器与 Service 只保证状态机合法，跨域联动（渠道同步、批次停售、陈列位解绑、"
    "订单影响清单）全部以 TODO 注释预留、当前不执行。这一取舍的代价是：在集成验证通过前，商品状态变更不会自动反映到线上目录与门店陈列，需运营"
    "在对应域手工跟进；其收益是商品域不反向依赖其它域、避免循环调用。安全上因缺少 food_cert_flag 校验，理论上存在“食安必填未齐仍可上架”的缺口，"
    "属以代码为准须记录的已知偏差（BR-09 未在上架链路强制）。",
    indent=True,
)

doc.h2("3.7  礼盒组合拆价活动图")
doc.figure(
    fig("07_礼盒组合拆价活动图.png"),
    "图 3-7  礼盒组合拆价活动图",
    [
        "ComboServiceImpl.splitPrice：查组合（不存在 COMMON_404）→查明细（空 COMMON_400）→totalPrice 为空则取组合 SKU 标准售价（取不到 COMMON_400）"
        "→total<0 抛 COMMON_400。若 splitRule=FIXED，各明细 allocated=fixedPrice（缺省 0）、weight=0 直接返回（FIXED 不保证合计等于总价）。",
        "否则按规则计算权重：BY_QTY 取 qty、BY_PRICE 取 sku.price*qty；totalWeight<=0 抛 COMMON_400；逐项分配——非末项 allocated=total*weight/totalWeight "
        "（2 位 HALF_UP），末项 allocated=剩余，从而把尾差归到末项，保证合计=礼盒总价。",
    ],
)
doc.para(
    "拆价边界：FIXED 规则直接按明细 fixedPrice 落额，不校验各明细之和是否等于总价、也不做尾差调整，属“约定由维护人保证合计”的宽松口径；"
    "BY_PRICE/BY_QTY 才做尾差归末项。当某明细 sku 缺失或价格为 0 时 BY_PRICE 权重为 0，若全为 0 则 totalWeight<=0 抛 COMMON_400；"
    "qty 必须大于 0（save 时校验）。拆价纯计算、不落库，结果仅用于下游按明细分账或价税拆分。",
    indent=True,
)

doc.h2("3.8  果切配方保存活动图")
doc.figure(
    fig("08_果切配方保存活动图.png"),
    "图 3-8  果切配方保存活动图",
    [
        "RecipeServiceImpl.save：先校验产出加工品 SKU 存在（否则 COMMON_404）；validateItems 校验每条原料占比与损耗率落在 [0,1]，"
        "且原料占比合计与 1 的偏差不大于 0.01，否则 COMMON_400；新建时 recipeNo 为空则生成 RC+时间戳+随机，判重（重复 COMMON_400）。",
        "保存配方头后，deleteByRecipeId 整体替换明细（先删后插），逐条校验 materialSkuId 存在（否则 COMMON_404）再保存。"
        "以代码为准：配方与明细为“整体替换式”更新，天然幂等；损耗率缺省 0，状态缺省 1-启用；停用即将 status 置 0。",
    ],
)
doc.para(
    "配方校验边界：占比合计容差固定 0.01，宁可放过 1% 的配置误差也不阻断保存；原料 SKU 与产出 SKU 均需存在于 art_sku，"
    "但不校验原料是否为在售、也不校验“产出 SKU 与原料 SKU 相同”的自引用。整体替换采用先 deleteByRecipeId 再逐条 insert，"
    "若中途某原料 SKU 不存在抛 COMMON_404 会因事务回滚而保留原明细（@Transactional rollbackFor=Exception.class），"
    "保证不会出现“删了没插回”的半更新。",
    indent=True,
)

doc.h2("3.9  临期折价处置泳道图")
doc.figure(
    fig("09_临期折价处置泳道图.png"),
    "图 3-9  临期折价处置泳道图",
    [
        "泳道划分门店运营、fci-art 定价域、fci-employee 审批域、fci-stk 库存域。门店运营提交临期折价后，fci-art 校验 batchId/rate、解析审批单；"
        "审批校验跨入 fci-employee，显式未通过抛 APR_001、不可达降级放行；回到 fci-art 取批次模板方案（空则 ART_007）并计算折后价，"
        "折后价低于成本保护线则抛 ART_006 改走报损。",
        "跨域边界：批次 status→2-折价中由 fci-stk 的 BatchService 负责，当前无可用接口，本模块降级为仅写价格方案、不写跨域数据（图中标注 TODO 未实现）。"
        "该泳道图把主成功路径、审批拒绝路径与成本拒绝路径三条真实分支并列呈现。",
    ],
)
doc.para(
    "审批降级语义：isApprovalPassed 对远程调用异常（审批域不可达）采取“降级放行、仅告警”，只有显式返回 false 才判定未通过；"
    "resolveApprovalId 对 approvalNo 查询失败则返回 null 并抛 APR_001。这一“不可达放行、明确拒绝才拦”的策略保证在审批中心抖动时"
    "不阻断门店临期处置，但代价是存在“审批实际未通过却因网络问题被放行”的风险，属可用性优先的取舍，需在运营侧配合事后审计。",
    indent=True,
)

# =====================================================================
# 4 设计文档 vs 代码 一致性核对表
# =====================================================================
doc.h1("4  「设计文档 vs 代码」一致性核对")
doc.para(
    "下表逐条对比权威设计文档（需求规格说明书、UML 模型集与用例规约、系统设计说明书、接口契约 ProductService.md / PricingService.md、"
    "90 接口清单总表、91 错误码字典、92 REST 接口一览、93 签名级契约）中的设计点与 fci-art-core 现有代码，标注是否一致，"
    "并给出以代码为准的修正说明。所有“代码实际”列均经源码核实，不含臆测。",
    indent=True,
)
doc.table(
    ["设计点 / 图", "设计文档口径", "代码实际", "是否一致", "以代码为准的修正说明"],
    [
        ["表数量与前缀", "SDD 4.2.1 商品与定价“7 张表”，表名 t_product/t_sku/t_price_plan/t_brand/t_category/t_promotion/t_shelf_position",
         "实际 12 张表、前缀 art_（后 5 张 art_recipe/art_recipe_item/art_combo/art_combo_item/art_change_log）",
         "否", "表名统一改 art_ 前缀；REQ-PROD-007/008 的加工品、组合装、变更追溯以 5 张扩展表落地，文档 7 张表未覆盖"],
        ["商品/SKU 四态状态机", "REQ 3.3.1 录入后置“待上架”；SDD 称 status 四态对齐状态图",
         "ArtConstants：0-草稿、1-在库、2-销售中、3-已下架；save 缺省 0-草稿，入库才 1-在库",
         "否(命名)", "代码无“待上架”态，以 0-草稿承接录入；SPU 与 SKU 各自独立流转，非文档设想的“SPU 由 SKU 聚合”"],
        ["calcPrice 签名", "PricingService.calcPrice(PricingContext ctx) → PriceResult（含 discountAmount/lineAmount/barBatch）",
         "calcPrice(Long skuId, Long storeId, BigDecimal qty, Long memberId) → PriceCalcResultVO（无行金额）",
         "否", "签名收敛为四标量入参；返回 VO 只有 unitPrice/originPrice/discountType/pricePlanId/promoId/sellable；qty 未参与计算"],
        ["会员等级折扣 / 临期折价", "契约 BR-05 按会员等级折扣率实时折算、按批次剩余效期落折扣档，calcPrice 含 batchId",
         "仅有“生效价格方案→SKU 会员价→标准售价”三级；等级折扣 TODO(CRM)，批次临期 TODO(STK)，无 batchId 入参",
         "否", "两处跨域逻辑以 TODO 占位未实现，属于能力未落地；图中按真实三级取价绘制"],
        ["同优先级冲突", "PricingService.md：同优先级多条生效属配置事故，抛 ART_010，不随机取",
         "代码 sort priority 后 get(0) 直接取首条；art_price_plan 无业务唯一键",
         "否", "未实现 ART_010 冲突检测，缺 DB 唯一键兜底；同优先级时行为依赖查询返回顺序"],
        ["上下架副作用", "onShelf 校验 food_cert_flag=1(BR-09)+批次可用量+ChannelSync 同步+operation_log；offShelf 批次停售/陈列位空位/渠道同步/额度",
         "onShelf 仅校验商品在售与 SKU 状态；offShelf 仅改状态，reason 未落库；无 food_cert/批次/渠道/日志/陈列位联动",
         "否", "契约要求的跨域副作用均未实现，代码只做状态位迁移，图 3-6 已如实标注"],
        ["错误码语义", "91 字典：ART_001 商品编码重复、ART_002 分类不存在/停用、ART_003 SKU 不存在、ART_004 食安必填未齐、ART_005 状态不允许上架、ART_006 状态不允许下架、ART_007 无生效价格、ART_008 折后价低于成本、ART_009 审批未通过、ART_010 价格时段冲突",
         "ArtConstants：ART_001 分类编码重复、ART_002 分类树非法、ART_003 商品编码重复、ART_004 商品状态非法、ART_005 SKU 编码重复、ART_006 价格低于成本、ART_007 价格方案非法、ART_008 不可售、ART_009 促销状态非法、ART_010 陈列位编码重复",
         "否(严重)", "ART_001~010 的语义与字典几乎整体错位，代码按自身业务重定义码段；第 6 章按代码真实触发点逐条列明"],
        ["REST 路径与分页", "92/93：动作冒号子路径 /skus/{skuId}:on-shelf、/prices:calc，统一 /api/v1 前缀，分页 pageNum/pageSize",
         "/products/{id}/on-shelf、/prices/calc、/price-plans/calc（斜杠分路径），无 /api/v1 前缀，分页 page/size 或 pageNo/pageSize",
         "否", "动作路径由冒号改斜杠；未加版本前缀；分页参数名不统一。管理端与内部接口路径按代码为准"],
        ["临期折价批次联动", "契约：写 t_price_plan(price_type=4) 且 t_batch.discount_rate/status=2 联动",
         "applyNearExpiryDiscount 仅写价格方案，批次状态由 STK BatchService 负责（无接口，降级）；并新增 approvalNo 入参",
         "部分", "跨域批次写未实现（降级）；签名增加 approvalNo 以支持审批单号解析"],
        ["类图结构与建模", "UML 类图含 Product/FreshProduct 泛化、PricingRule/TimeDiscountRule 策略接口（模板方法/策略模式）",
         "单一实体 TProduct（无继承）；无策略接口，计价内联在 PricePlanServiceImpl.calcPrice",
         "否", "未按类图实现泛化与策略模式；图 5-1 按真实实体与服务接口绘制"],
        ["分级标准 listGradeStandards", "REQ-PROD-003：定义果径、单果重、合格率、糖度指标区间与等级对应价格档",
         "仅取品类下 SKU 已维护的 grade 枚举，description=\"等级 X\"，无区间指标",
         "否", "GradeStandardVO 注释亦承认“当前为等级枚举，接口形态预留区间扩展”，指标区间未落地"],
        ["成本保护口径", "checkCostProtection：成本优先取 t_sku_cost（batch 成本），缺失回落 t_sku.cost_price",
         "直接取 art_sku.cost_price（本域无 t_sku_cost 表）",
         "否", "成本口径单一化为 art_sku.cost_price，符合“本域成本口径单一”的代码实现"],
        ["促销状态机", "用例/契约：草稿→待开始→进行中→已结束/已终止（时间窗口驱动）",
         "start：0/1→2 进行中；stop：2/1→4 已终止；无“待开始→已结束”自动时间驱动逻辑",
         "部分", "状态迁移仅由手动 start/stop 触发，未实现时间窗口自动流转"],
        ["变更追溯落点", "需求：变更以字段级流水留痕（商品/价格）",
         "ProductServiceImpl.save 记 PRODUCT 快照差异；PricePlanServiceImpl.save 记 PRICE 前后 price/status；写入 art_change_log",
         "基本一致", "SKU/促销等其它业务未接变更日志，仅商品与价格方案留痕"],
    ],
    widths=[1.05, 2.05, 2.05, 0.65, 1.7],
)
doc.para(
    "核对结论：本模块“商品/SKU 四态、SKU 建档与成本保护、礼盒拆价、果切配方、分类树与临期阈值、陈列位流转、变更追溯”等核心实现与设计文档一致；"
    "主要偏差集中在三类：①命名与结构口径（t_→art_ 前缀、7→12 张表、四态命名“待上架/草稿”、类图泛化与策略模式未落地）；"
    "②跨域降级未落地（会员等级折扣、临期批次联动、上下架渠道同步与批次校验、分级指标区间）；③错误码语义被代码整体重定义（ART_001~010）"
    "与 REST 路径/分页口径差异。上述偏差均已在正文与图中按代码真实行为呈现，未做超出代码的臆测设计。",
    indent=True,
)
doc.para(
    "核对方法与取舍：本次核对以“源码可证实”为唯一标准，凡代码无对应实现者一律标注“未实现/降级”，不因设计文档的设想而补画功能；"
    "凡代码与文档语义冲突者，取代码实际行为并在本表给出修正说明。由此产生的结论并非评判设计优劣，而是给出可信的“当前系统事实”，"
    "供联调、测试与后续迭代据此对齐基线。需要强调，第 3、5 章所有图均按代码真实分支绘制，与本章表格结论互相印证，避免“图说一套、表说一套”。",
    indent=True,
)

# =====================================================================
# 5 类图与数据模型
# =====================================================================
doc.h1("5  类图与数据模型")
doc.h2("5.1  领域类图")
doc.figure(
    fig("10_商品定价领域类图.png"),
    "图 5-1  商品与定价域领域类图",
    [
        "依据 fci-art-core 的 12 个实体（entity）与 11 个服务接口（impl 实现）绘制。实体字段名与类型与 Java 类逐一对应："
        "TCategory→art_category、TBrand→art_brand、TProduct→art_product、TSku→art_sku、TPricePlan→art_price_plan、"
        "TPromotion→art_promotion、TShelfPosition→art_shelf_position、TArtRecipe→art_recipe、TArtRecipeItem→art_recipe_item、"
        "TArtCombo→art_combo、TArtComboItem→art_combo_item、TArtChangeLog→art_change_log。",
        "关系：TCategory 自关联（parent_id，0 为顶级）聚合 TProduct；TProduct 1:N TSku；TSku 1:N TPricePlan；"
        "TArtRecipe 1:N TArtRecipeItem（组合）、TArtCombo 1:N TArtComboItem（组合）。TBrand 与 TProduct 为可选关联（brandId=0 表示无品牌）。"
        "服务层为接口+实现（*ServiceImpl），PricePlanServiceImpl.calcPrice 为核心计价方法，PricingServiceImpl 为定价出口。",
    ],
)
doc.para(
    "服务职责划分：CategoryService/BrandService/ProductService/SkuService 构成档案主数据服务组，负责树结构、四态状态机与编码唯一；"
    "PricePlanService 负责价格方案维护与 calcPrice 取价主链，PricingService 作为定价出口负责舍入、成本保护、生效清单与临期折价，"
    "二者按“维护 vs 出口”分工；PromotionService、ShelfPositionService、RecipeService、ComboService 负责运营类台账与拆价计算；"
    "ArtChangeLogService 以 record/recordDiff 提供字段级留痕，被 ProductServiceImpl 与 PricePlanServiceImpl 复用。"
    "所有 Service 通过构造器注入（@RequiredArgsConstructor），仓储层以 Spring Data JPA 接口实现，无跨域 Repository 注入，符合“跨域只经 Service 接口”。",
    indent=True,
)
doc.h2("5.2  数据表清单（12 张）")
doc.para(
    "库 fci_retail，表前缀 art_，无物理外键（跨表以逻辑外键关联），Hibernate ddl-auto=none，JSON 列（spec_json/rule_json/scope_json）"
    "以 String 映射、应用层序列化。下表列出 12 张表的中文名与关键唯一键（依据 docs/sql/02_ART_商品与定价.sql 与 docs/ddl/fci_art_prod_ext.sql）。",
    indent=True,
)
doc.table(
    ["#", "表名", "中文", "关键唯一键 / 主要索引"],
    [
        ["1", "art_category", "商品分类（自关联多级）", "uk_category_category_code(category_code)"],
        ["2", "art_brand", "商品品牌", "uk_brand_brand_name(brand_name)"],
        ["3", "art_product", "商品基本信息（SPU）", "uk_product_product_code(product_code)"],
        ["4", "art_sku", "商品 SKU（规格·价格·计量）", "uk_sku_sku_code(sku_code)、uk_sku_barcode(barcode)"],
        ["5", "art_price_plan", "价格方案（标价/会员价/活动价/临期折价）", "无业务唯一键；idx_price_lookup(sku_id,store_id,effect_start,effect_end)、idx_price_batch(batch_id)"],
        ["6", "art_promotion", "促销活动", "uk_promotion_promo_no(promo_no)"],
        ["7", "art_shelf_position", "陈列位（区/架/层/列）", "uk_shelf_position_position_code(position_code)"],
        ["8", "art_recipe", "果切加工配方主表", "uk_recipe_no(recipe_no)、idx_recipe_output_sku(output_sku_id)"],
        ["9", "art_recipe_item", "果切配方原料明细", "无唯一键；idx_recipe_item_recipe(recipe_id)"],
        ["10", "art_combo", "礼盒组合主表", "uk_combo_no(combo_no)、idx_combo_sku(combo_sku_id)"],
        ["11", "art_combo_item", "礼盒组合明细与拆价", "无唯一键；idx_combo_item_combo(combo_id)"],
        ["12", "art_change_log", "商品/价格关键字段变更追溯", "无唯一键；idx_change_biz(biz_type,biz_id)、idx_change_sku、idx_change_operator、idx_change_time"],
    ],
    widths=[0.4, 1.55, 2.05, 3.55],
)
doc.para(
    "数据模型说明：12 张表均满足第三范式；art_product 将分类、品牌独立成表以消除传递依赖，art_sku 以 spec_json 承载规格弹性字段；"
    "加工与组合以“主表 + 明细表”成对出现（art_recipe/art_recipe_item、art_combo/art_combo_item），明细通过逻辑外键 recipe_id/combo_id "
    "组合于主表；art_change_log 为只追加的审计流水，按 biz_type/biz_id、ref_sku_id、operator_emp_id、change_time 建四类索引以支撑多维追溯。"
    "除 art_price_plan 缺少业务唯一键外，其余表均有明确唯一键；art_sku 以 sku_code 与 barcode 双唯一保障多渠道映射不串档。"
    "所有关联为逻辑外键、无物理外键，符合“高写入表不建物理约束、避免锁放大”的全局规范。",
    indent=True,
)
doc.para(
    "审计与软删：12 张表统一含 create_time/update_time/is_deleted（is_deleted=1 表示软删除）；art_change_log 除记录业务字段外还冗余 id/biz_id 等。"
    "价格方案表未建立业务唯一键，是第 4 章“同优先级冲突无法由数据库兜底”的结构性成因；商家若需强约束应在 (sku_id,store_id,price_type,priority,effect_start) 上补唯一索引。",
    indent=True,
)

# =====================================================================
# 6 接口与错误码对照
# =====================================================================
doc.h1("6  接口与错误码对照")
doc.h2("6.1  动作端点（REST）")
doc.para("以下为代码真实存在的非 CRUD 动作端点，均带 @PreAuthorize 权限点；以代码路径为准（非设计文档冒号式）。", indent=True)
doc.table(
    ["#", "方法", "路径", "服务方法", "主要错误码"],
    [
        ["1", "POST", "/products/{id}/on-stock", "ProductServiceImpl.onStock", "ART_004/COMMON_404"],
        ["2", "POST", "/products/{id}/on-shelf", "ProductServiceImpl.onShelf", "ART_004/COMMON_404"],
        ["3", "POST", "/products/{id}/off-shelf", "ProductServiceImpl.offShelf(reason)", "ART_004/COMMON_404"],
        ["4", "POST", "/skus/{id}/on-shelf", "SkuServiceImpl.onShelf", "ART_004/COMMON_404"],
        ["5", "POST", "/skus/{id}/off-shelf", "SkuServiceImpl.offShelf", "ART_004/COMMON_404"],
        ["6", "GET", "/prices/calc、/price-plans/calc", "PricePlanServiceImpl.calcPrice", "ART_008/COMMON_404"],
        ["7", "GET", "/prices/effective", "PricingServiceImpl.listEffectivePrice", "COMMON_400"],
        ["8", "POST", "/prices/near-expiry-discount", "PricingServiceImpl.applyNearExpiryDiscount", "ART_006/ART_007/APR_001/COMMON_400"],
        ["9", "GET", "/prices/cost-protection", "PricingServiceImpl.checkCostProtection", "COMMON_400/COMMON_404"],
        ["10", "GET", "/prices/round", "PricingServiceImpl.roundAmount", "COMMON_400"],
        ["11", "POST", "/categories/{id}/disable", "CategoryServiceImpl.disable", "COMMON_409/COMMON_404"],
        ["12", "POST", "/promotions/{id}/start", "PromotionServiceImpl.start", "ART_009/COMMON_404"],
        ["13", "POST", "/promotions/{id}/stop", "PromotionServiceImpl.stop", "ART_009/COMMON_404"],
        ["14", "POST", "/shelf-positions/{id}/bind|unbind|disable", "ShelfPositionServiceImpl.bindSku/unbind/disable", "COMMON_404/COMMON_409"],
        ["15", "POST", "/processed-goods/recipes/{id}/disable", "RecipeServiceImpl.disable", "COMMON_404"],
        ["16", "GET", "/combos/{id}/split-price", "ComboServiceImpl.splitPrice", "COMMON_400/COMMON_404"],
    ],
    widths=[0.35, 0.6, 2.55, 2.1, 1.9],
)
doc.h2("6.2  管理端资源 CRUD 端点")
doc.para(
    "管理端 REST 资源（save 兼新建/修改，@Valid 校验，权限点 art:*:manage、art:*:view）：/categories（POST 保存、GET /{id}、GET 列表、GET /search）、"
    "/brands（POST、GET /{id}、GET 列表）、/products（POST、GET /{id}、GET 分页）、/skus（POST、GET /{id}、GET 列表）、"
    "/price-plans（POST、GET /{id}、GET 列表、POST /{id}/disable）、/promotions（POST、GET /{id}、GET 分页）、"
    "/shelf-positions（POST、GET /{id}、GET 按门店）、/processed-goods/recipes（POST、GET /{id}、GET 按产出SKU）、"
    "/combos（POST、GET /{id}、GET 按礼盒SKU）、/change-logs（GET 分页查询）。",
    indent=True,
)
doc.para(
    "管理端 CRUD 与动作端点的关系：管理端资源用于建档与常规维护（save 兼新建/修改、getById、列表/分页、disable），状态流转与计价等"
    "“业务动作”则单独以子路径暴露（on-stock/on-shelf/off-shelf、start/stop、bind/unbind/disable、split-price、near-expiry-discount、"
    "cost-protection、round）。这种“资源 CRUD + 动作子路径”的风格与 92 一览的“动作冒号子路径”目标一致，仅分隔符由冒号改为斜杠。"
    "管理端每一写接口都经 @Valid 参数校验与 @PreAuthorize 权限点双重把关，读接口仅 @PreAuthorize，保证越权与非法入参在进入 Service 前即被拦截。",
    indent=True,
)
doc.h2("6.3  内部 Feign 端点（/inner/art/**）")
doc.table(
    ["方法", "路径", "返回", "实现", "消费方"],
    [
        ["getSku", "GET /inner/art/sku/{skuId}（别名 /skus/{skuId}）", "ApiResult<SkuInfoVO>", "InnerArtController.getSku（sku+product 拼装，含保质期/温区）", "STORE/OMP 价差、PUR/STK 校验"],
        ["getNearExpiryDays", "GET /inner/art/categories/{categoryId}/near-expiry-days", "ApiResult<Integer>", "InnerArtController（CategoryRepository 直查）", "STK 临期阈值"],
        ["listGradeStandards", "GET /inner/art/grade-standards?categoryId=", "ApiResult<List<GradeStandardVO>>", "InnerArtController（按品类下 SKU 等级枚举）", "PUR 验收入库定级"],
        ["calcPrice", "GET /inner/art/price/calc?skuId=&storeId=&qty=&memberId=", "ApiResult<PriceCalcResultVO>", "PricePlanServiceImpl.calcPrice", "OMS 下单计价"],
        ["listSellable", "GET /inner/art/skus/sellable?storeId=&categoryId=&pageNo=&pageSize=", "ApiResult<List<SkuInfoVO>>", "SkuServiceImpl.listSellable（销售中且 onlineFlag=1）", "OMP 线上可售目录"],
    ],
    widths=[1.15, 2.4, 1.35, 2.0, 1.1],
)
doc.para(
    "内部接口使用约定：/inner/art/** 五个端点均以 ApiResult 包裹，约定“查不到返回 data=null、不抛 4xx”，以支撑跨域降级——"
    "例如 getSku 查不到 SKU 返回 null、getNearExpiryDays 分类不存在返回 null，消费方据此走兜底而非中断链路。"
    "calcPrice 在内部端点与 REST 端点复用同一 PricePlanServiceImpl.calcPrice 实现，保证 OMS 计价与 POS 询价口径一致。"
    "listSellable 仅返回“销售中且 onlineFlag=1”的 SKU，天然把未上架、已下架的 SKU 挡在线上目录之外。",
    indent=True,
)

doc.h2("6.4  ART_ 错误码真实触发点")
doc.para(
    "以下按代码 ArtConstants 的真实语义逐条列出错误码触发点（与 91 错误码字典语义的差异见第 4 章第 7 行）。APR_001 来自 fci-common 的 "
    "ErrorCode.APR_001，用于临期改价审批未通过。",
    indent=True,
)
doc.table(
    ["错误码", "代码语义（ArtConstants）", "真实触发点"],
    [
        ["ART_001", "ERR_CATEGORY_CODE_EXISTS 分类编码已存在", "CategoryServiceImpl.save（新建时 findByCategoryCode 命中）"],
        ["ART_002", "ERR_CATEGORY_TREE_INVALID 分类树非法", "CategoryServiceImpl.save（父分类不存在/父为自身/层级>4）"],
        ["ART_003", "ERR_PRODUCT_CODE_EXISTS 商品编码已存在", "ProductServiceImpl.save（新建时 findByProductCode 命中）"],
        ["ART_004", "ERR_PRODUCT_STATUS_INVALID 状态非法", "ProductServiceImpl.onStock/onShelf/offShelf；SkuServiceImpl.onShelf/offShelf"],
        ["ART_005", "ERR_SKU_CODE_EXISTS SKU 编码/条码重复", "SkuServiceImpl.save（findBySkuCode / findByBarcode 命中他人）"],
        ["ART_006", "ERR_PRICE_BELOW_COST 价格低于成本", "SkuServiceImpl.save（售价/会员价<成本）；PricePlanServiceImpl.save；PricingServiceImpl.applyNearExpiryDiscount"],
        ["ART_007", "ERR_PRICE_PLAN_INVALID 价格方案非法", "PricePlanServiceImpl.save（effectEnd<=effectStart）；applyNearExpiryDiscount（批次无关联方案）"],
        ["ART_008", "ERR_NOT_SELLABLE 不可售", "PricePlanServiceImpl.calcPrice（SKU 或商品非销售中）"],
        ["ART_009", "ERR_PROMO_STATUS_INVALID 促销状态非法", "PromotionServiceImpl.start / stop（状态不满足前置）"],
        ["ART_010", "ERR_SHELF_POSITION_EXISTS 陈列位编码已存在", "ShelfPositionServiceImpl.save（新建时 findByPositionCode 命中）"],
        ["APR_001", "审批未通过（ErrorCode.APR_001）", "PricingServiceImpl.applyNearExpiryDiscount（approvalId 校验为 false / approvalNo 解析不通过 / 未提供审批）"],
        ["COMMON_400/401/404/409", "参数/未登录/不存在/冲突（fci-common ErrorCode）", "各 Service 的空值校验、OperatorContext 缺失、findById 未命中、唯一键或前置冲突"],
    ],
    widths=[1.25, 2.45, 3.9],
)
doc.para(
    "接口与文档一致性总述：本模块代码暴露的 REST 端点数量显著多于 92_REST 一览（该一览仅列 11 条 ART 核心接口），差异主要来自管理端 CRUD、"
    "动作端点细化与 /inner/art/** 内部接口，属能力扩展而非冲突。路径风格上，代码用斜杠子路径（/products/{id}/on-shelf）替代设计文档的冒号动作"
    "（/skus/{skuId}:on-shelf），且未加 /api/v1 版本前缀，调用方与网关应以代码实测路径与 Swagger 为准。错误码方面，ART_001~010 的语义被代码"
    "整体重定义，与 91 字典不一致，跨模块联调时应以本模块 6.4 节所列真实触发点为准，避免按字典语义误判。权限层面，所有管理端点以 @PreAuthorize "
    "权限点保护，内部端点以 fci-security 签名头保护，鉴权失败按全局规范返回 401/403，不进入业务错误码体系。",
    indent=True,
)

doc.para(
    "本章接口与错误码以代码为唯一事实来源，凡与 90/91/92/93 号契约文档不一致处均在第 4 章列明。后续若按设计文档收敛接口风格"
    "（冒号动作、/api/v1 前缀、pageNum/pageSize），需同步调整网关路由与前端的联调基线，避免路径双写。错误码方面建议优先修复 "
    "ART_001~010 的语义错位，使跨模块依据统一字典判读，从而降低联调与排障成本。",
    indent=True,
)

doc.save(OUT)
print("done")