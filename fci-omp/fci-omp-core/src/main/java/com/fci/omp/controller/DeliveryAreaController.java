package com.fci.omp.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.omp.dto.query.DeliveryAreaQuery;
import com.fci.omp.dto.cmd.DeliveryAreaSaveCmd;
import com.fci.omp.dto.vo.DeliveryAreaVO;
import com.fci.omp.service.DeliveryAreaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('omp:delivery-area')")
@Tag(name = "配送范围与时效承诺")
public class DeliveryAreaController {

    private final DeliveryAreaService deliveryAreaService;

    @GetMapping("/delivery-areas")
    @Operation(summary = "分页查询配送区域")
    public ApiResult<PageResult<DeliveryAreaVO>> page(DeliveryAreaQuery query) {
        return ApiResult.ok(deliveryAreaService.page(query));
    }

    @GetMapping("/delivery-areas/{id}")
    @Operation(summary = "查询配送区域详情")
    public ApiResult<DeliveryAreaVO> get(
            @Parameter(description = "配送区域ID", example = "1") @PathVariable("id") Long id) {
        return ApiResult.ok(deliveryAreaService.get(id));
    }

    @GetMapping("/delivery-areas:check")
    @Operation(summary = "校验配送区域覆盖", description = "按门店与区域编码判定是否在配送范围内；也可由 lng、lat 经纬度判定")
    public ApiResult<DeliveryAreaVO> check(
            @Parameter(description = "门店ID", example = "1") @RequestParam(value = "storeId", required = false, defaultValue = "1") Long storeId,
            @Parameter(description = "区域编码", example = "AREA001") @RequestParam(value = "areaCode", required = false, defaultValue = "AREA001") String areaCode) {
        return ApiResult.ok(deliveryAreaService.checkCoverage(storeId, areaCode));
    }

    @PostMapping("/delivery-areas")
    @Operation(summary = "新增配送区域")
    public ApiResult<Long> create(@Valid @RequestBody DeliveryAreaSaveCmd cmd) {
        return ApiResult.ok(deliveryAreaService.create(cmd));
    }

    @PutMapping("/delivery-areas/{id}")
    @Operation(summary = "变更配送区域")
    public ApiResult<Void> update(
            @Parameter(description = "配送区域ID", example = "1") @PathVariable("id") Long id,
            @Valid @RequestBody DeliveryAreaSaveCmd cmd) {
        deliveryAreaService.update(id, cmd);
        return ApiResult.ok();
    }

    @DeleteMapping("/delivery-areas/{id}")
    @Operation(summary = "删除配送区域")
    public ApiResult<Void> delete(
            @Parameter(description = "配送区域ID", example = "1") @PathVariable("id") Long id) {
        deliveryAreaService.delete(id);
        return ApiResult.ok();
    }
}