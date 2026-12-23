# fci-omp（线上商城运营域，M05）

负责人：丁宇轩

## 一、本模块对外提供的 Feign 接口

| 方法 | HTTP 路径 | 返回 | 消费方与用途 |
|---|---|---|---|
| sellable | GET /inner/omp/sellable | ApiResult<ChannelSellable> | 已提供，当前未见其他模块直接调用 |
| channelRatio | GET /inner/omp/channel/ratio | ApiResult<BigDecimal> | fci-stk（渠道可售占比计算） |
| offShelf | POST /inner/omp/off-shelf | ApiResult<Void> | fci-stk（批次检疫不合格停售） |
| resolve | POST /inner/omp/resolve | ApiResult<MappingResult> | fci-oms（平台来单映射与价差解析） |
| publishSellable | POST /inner/omp/publish-sellable | ApiResult<Void> | 已提供（库存在售刷新，当前主要由本模块 MQ 消费者触发） |

Feign 服务名：`fci-omp`；默认端口：9400。

## 二、其他模块为本模块提供的 Feign 接口

| 来源模块 | 接口类 | 使用的方法 | 本模块用途 |
|---|---|---|---|
| fci-art | RemoteArtService | listSellable(storeId, categoryId, pageNo, pageSize) | 线上可售目录聚合 |
| fci-store | RemoteStoreService | delivery(storeId) | 配送范围与时效校验 |

## 三、说明

- 对外接口类：com.fci.omp.api.service.RemoteOmpService（Feign 服务名 fci-omp）。
