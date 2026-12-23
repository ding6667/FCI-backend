fci-omp（线上商城运营域，M05）
负责人：丁宇轩

一、本模块对外提供的 Feign 接口
1. sellable  GET /inner/omp/sellable  返回 ApiResult<ChannelSellable>；消费方：已提供，当前未见其他模块直接调用
2. channelRatio  GET /inner/omp/channel/ratio  返回 ApiResult<BigDecimal>；消费方：fci-stk（渠道可售占比计算）
3. offShelf  POST /inner/omp/off-shelf  返回 ApiResult<Void>；消费方：fci-stk（批次检疫不合格停售）
4. resolve  POST /inner/omp/resolve  返回 ApiResult<MappingResult>；消费方：fci-oms（平台来单映射与价差解析）
5. publishSellable  POST /inner/omp/publish-sellable  返回 ApiResult<Void>；消费方：已提供（库存在售刷新，当前主要由本模块 MQ 消费者触发）

二、其他模块为本模块提供的 Feign 接口
1. 来源 fci-art；接口类 RemoteArtService；使用 listSellable(storeId, categoryId, pageNo, pageSize)；用途：线上可售目录聚合
2. 来源 fci-store；接口类 RemoteStoreService；使用 delivery(storeId)；用途：配送范围与时效校验

三、说明
- 对外接口类：com.fci.omp.api.service.RemoteOmpService（Feign 服务名 fci-omp）。
