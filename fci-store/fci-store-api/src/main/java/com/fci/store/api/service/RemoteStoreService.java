package com.fci.store.api.service;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.fci.common.api.ApiResult;
import com.fci.store.api.StoreFeignInnerConfig;
import com.fci.store.api.dto.StoreBrief;
import com.fci.store.api.dto.StoreDelivery;

@FeignClient(contextId = "remoteStoreService", name = "fci-store",
             url = "${fci.store.base-url:http://localhost:9300}",
             configuration = StoreFeignInnerConfig.class)
public interface RemoteStoreService {

    @GetMapping("/inner/store/brief")
    ApiResult<StoreBrief> brief(@RequestParam("id") Long id);

    @GetMapping("/inner/store/briefs")
    ApiResult<List<StoreBrief>> briefs(@RequestParam("ids") List<Long> ids);

    @GetMapping("/inner/store/delivery")
    ApiResult<StoreDelivery> delivery(@RequestParam("storeId") Long storeId);
}