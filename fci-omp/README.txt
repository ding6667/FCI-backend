模块：fci-omp（线上运营域）
负责人：丁宇轩

一、本模块对外提供的 Feign 接口
接口类：com.fci.omp.api.service.RemoteOmpService（Feign 服务名：fci-omp）
提供给以下模块调用：fci-stk（渠道可售量/下架）；fci-oms（已依赖 omp-api，可售刷新由本模块 MQ 消费者消费）
方法：
1. sellable(skuId, storeId, ...)      GET  /inner/omp/sellable          返回 ChannelSellable（渠道可售量）
2. channelRatio(skuId, storeId, ...)  GET  /inner/omp/channel/ratio     返回 BigDecimal（渠道占比）
3. offShelf(skuId, storeId)           POST /inner/omp/off-shelf         下架渠道商品
4. resolve(PlatformResolveCmd)        POST /inner/omp/resolve           返回 MappingResult（平台来单映射解析）
5. publishSellable(skuId, storeId)    POST /inner/omp/publish-sellable  刷新渠道可售

二、其他模块为本模块提供的 Feign 接口
来源模块：fci-store
接口类：com.fci.store.api.service.RemoteStoreService（Feign 服务名：fci-store）
启用方式：本模块 @EnableFeignClients(basePackages = "com.fci.store.api")
用途：取门店配送信息用于配送范围校验（DeliveryAreaServiceImpl 调用 delivery）