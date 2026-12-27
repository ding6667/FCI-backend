package com.fci.store.controller;

import com.fci.common.api.ApiResult;
import com.fci.store.api.dto.StoreBrief;
import com.fci.store.api.dto.StoreDelivery;
import com.fci.store.api.dto.StoreMallBrief;
import com.fci.store.entity.Store;
import com.fci.store.repository.StoreRepository;
import com.fci.store.service.StoreService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;

/**
 * 门店域内部只读接口，供 employee 经 Feign 获取门店名。
 *
 * <p>
 * 未命中的门店返回 {@code data=null} 或直接跳过，不以 4xx 中断跨域降级。
 * </p>
 */
@RestController
@RequestMapping("/inner/store")
@RequiredArgsConstructor
@Tag(name = "内部接口")
public class InnerStoreController {

    private final StoreService storeService;

    private final StoreRepository storeRepository;

    @GetMapping("/brief")
    @Operation(summary = "按 ID 查询门店简报")
    public ApiResult<StoreBrief> brief(
            @Parameter(description = "门店 ID", example = "1") @RequestParam(value = "id", required = false, defaultValue = "1") Long id) {
        return ApiResult.ok(storeService.findBrief(id));
    }

    @GetMapping("/briefs")
    @Operation(summary = "批量查询门店简报")
    public ApiResult<List<StoreBrief>> briefs(
            @Parameter(description = "门店 ID 列表", example = "1,2") @RequestParam(value = "ids", required = false, defaultValue = "1,2") List<Long> ids) {
        return ApiResult.ok(storeService.findBriefs(ids));
    }

    @GetMapping("/delivery")
    @Operation(summary = "按 ID 查询门店配送信息")
    public ApiResult<StoreDelivery> delivery(
            @Parameter(description = "门店 ID", example = "1") @RequestParam(value = "storeId", required = false, defaultValue = "1") Long storeId) {
        return ApiResult.ok(storeService.findDelivery(storeId));
    }

    @GetMapping("/mall-brief")
    @Operation(summary = "I11 门店顾客端展示简报（不存在返回 data=null）")
    public ApiResult<StoreMallBrief> mallBrief(@RequestParam(value = "id", required = false) Long id) {
        if (id == null) {
            return ApiResult.ok(null);
        }
        return ApiResult.ok(storeRepository.findById(id).map(InnerStoreController::toMallBrief).orElse(null));
    }

    @GetMapping("/mall-list")
    @Operation(summary = "营业中门店列表（顾客端门店切换）")
    public ApiResult<List<StoreMallBrief>> mallList() {
        List<StoreMallBrief> list = storeRepository.findAll().stream()
                .filter(s -> Integer.valueOf(1).equals(s.getStatus()))
                .sorted(Comparator.comparing(Store::getId))
                .map(InnerStoreController::toMallBrief)
                .toList();
        return ApiResult.ok(list);
    }

    private static StoreMallBrief toMallBrief(Store s) {
        return new StoreMallBrief(s.getId(), s.getStoreName(), s.getAddress(), s.getBusinessHours(),
                Integer.valueOf(1).equals(s.getSupportsDelivery()), Integer.valueOf(1).equals(s.getSupportsPickup()),
                s.getStatus(), s.getLongitude(), s.getLatitude());
    }

}