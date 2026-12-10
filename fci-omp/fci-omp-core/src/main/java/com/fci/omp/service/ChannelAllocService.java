package com.fci.omp.service;

import com.fci.common.api.PageResult;
import com.fci.omp.api.dto.ChannelSellable;
import com.fci.omp.dto.query.ChannelAllocQuery;
import com.fci.omp.dto.cmd.ChannelAllocSaveCmd;
import com.fci.omp.dto.vo.ChannelAllocVO;

public interface ChannelAllocService {

    PageResult<ChannelAllocVO> page(ChannelAllocQuery query);

    ChannelAllocVO get(Long id);

    Long create(ChannelAllocSaveCmd cmd);

    void update(Long id, ChannelAllocSaveCmd cmd);

    void delete(Long id);

    /**
     * 记录一次渠道同步结果：失败时置 conservativeFlag=1 并保留失败原因，成功时恢复。
     */
    void sync(Long id, Integer syncStatus, String failReason);

    /**
     * 查询某「SKU+门店+渠道」的对外可售量，未配置返回 {@code null}。
     */
    ChannelSellable findSellable(Long skuId, Long storeId, String channel);

    /**
     * 查询某「SKU+门店+渠道」的分配比例，未配置返回 {@link java.math.BigDecimal#ONE}。
     */
    java.math.BigDecimal channelRatio(Long skuId, Long storeId, String channel);

    /**
     * 停售下架：把该「SKU+门店」全部渠道分配置为停售并转保守，重复调用幂等。
     */
    void offShelf(Long skuId, Long storeId);
}