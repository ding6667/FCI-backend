package com.fci.omp.controller;

import com.fci.common.api.ApiResult;
import com.fci.omp.api.dto.ChannelSellable;
import com.fci.omp.api.dto.PlatformResolveCmd;
import com.fci.omp.dto.vo.MappingResult;
import com.fci.omp.service.ChannelAllocService;
import com.fci.omp.service.ChannelSyncService;
import com.fci.omp.service.PlatformMappingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/**
 * OMP 域内部只读接口，供其他模块经 Feign 查询渠道对外可售量。
 *
 * <p>未配置的「SKU+门店+渠道」返回 {@code data=null}，不以 4xx 中断跨域降级。</p>
 */
@RestController
@RequestMapping("/inner/omp")
@RequiredArgsConstructor
@Tag(name = "内部接口")
public class InnerOmpController {

    private final ChannelAllocService channelAllocService;
    private final PlatformMappingService platformMappingService;
    private final ChannelSyncService channelSyncService;

    @GetMapping("/sellable")
    @Operation(summary = "查询渠道对外可售量")
    public ApiResult<ChannelSellable> sellable(
            @Parameter(description = "SKU ID", example = "1") @RequestParam(value = "skuId", required = false, defaultValue = "1") Long skuId,
            @Parameter(description = "门店ID", example = "1") @RequestParam(value = "storeId", required = false, defaultValue = "1") Long storeId,
            @Parameter(description = "渠道（POS/SELF_MP/MEITUAN/ELEME/DOUYIN）", example = "MEITUAN") @RequestParam(value = "channel", required = false, defaultValue = "MEITUAN") String channel) {
        return ApiResult.ok(channelAllocService.findSellable(skuId, storeId, channel));
    }

    @GetMapping("/channel/ratio")
    @Operation(summary = "查询渠道分配比例")
    public ApiResult<BigDecimal> channelRatio(
            @Parameter(description = "SKU ID", example = "1") @RequestParam(value = "skuId", required = false, defaultValue = "1") Long skuId,
            @Parameter(description = "门店ID", example = "1") @RequestParam(value = "storeId", required = false, defaultValue = "1") Long storeId,
            @Parameter(description = "渠道（POS/SELF_MP/MEITUAN/ELEME/DOUYIN）", example = "MEITUAN") @RequestParam(value = "channel", required = false, defaultValue = "MEITUAN") String channel) {
        return ApiResult.ok(channelAllocService.channelRatio(skuId, storeId, channel));
    }

    @PostMapping("/off-shelf")
    @Operation(summary = "停售下架该 SKU 在门店的全部渠道分配")
    public ApiResult<Void> offShelf(
            @Parameter(description = "SKU ID", example = "1") @RequestParam(value = "skuId", required = false, defaultValue = "1") Long skuId,
            @Parameter(description = "门店ID", example = "1") @RequestParam(value = "storeId", required = false, defaultValue = "1") Long storeId) {
        channelAllocService.offShelf(skuId, storeId);
        return ApiResult.ok();
    }

    @PostMapping("/resolve")
    @Operation(summary = "解析平台订单行的本地映射与价差")
    public ApiResult<MappingResult> resolve(@RequestBody PlatformResolveCmd cmd) {
        return ApiResult.ok(platformMappingService.resolve(cmd.getPlatformId(), cmd.getPlatformSkuId(),
                cmd.getStoreId(), cmd.getPlatformPrice()));
    }

    @PostMapping("/publish-sellable")
    @Operation(summary = "重算并下发某 SKU 在门店下所有渠道的可售量")
    public ApiResult<Void> publishSellable(
            @Parameter(description = "SKU ID", example = "1") @RequestParam(value = "skuId", required = false, defaultValue = "1") Long skuId,
            @Parameter(description = "门店ID", example = "1") @RequestParam(value = "storeId", required = false, defaultValue = "1") Long storeId) {
        channelSyncService.publishSellable(skuId, storeId);
        return ApiResult.ok();
    }
}