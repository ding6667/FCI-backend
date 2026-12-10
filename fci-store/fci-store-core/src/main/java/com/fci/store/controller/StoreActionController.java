package com.fci.store.controller;

import com.fci.common.api.ApiResult;
import com.fci.store.dto.cmd.StoreStatusCmd;
import com.fci.store.dto.vo.LicenseCheckVO;
import com.fci.store.dto.vo.StoreVO;
import com.fci.store.service.StoreService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 门店动作端点（store-interface.md §7.1 #2~#4）。
 *
 * <p>
 * 路径含 `:` 动作后缀，与 `/stores` 下的 CRUD 资源路径共存。
 * </p>
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "门店动作")
public class StoreActionController {

    private final StoreService storeService;

    @GetMapping("/stores:nearby")
    @PreAuthorize("hasAnyAuthority('store:store', 'store:license')")
    @Operation(summary = "按坐标查询附近营业门店")
    public ApiResult<List<StoreVO>> nearby(
            @Parameter(description = "经度", example = "116.40") @RequestParam(value = "lng", required = false, defaultValue = "116.40") BigDecimal lng,
            @Parameter(description = "纬度", example = "39.90") @RequestParam(value = "lat", required = false, defaultValue = "39.90") BigDecimal lat,
            @Parameter(description = "半径（公里）", example = "5") @RequestParam(value = "radiusKm", required = false, defaultValue = "5") Integer radiusKm) {
        return ApiResult.ok(storeService.listOpenStores(lng, lat, radiusKm));
    }

    @PostMapping("/stores/{storeId}:status")
    @PreAuthorize("hasAuthority('store:status:update')")
    @Operation(summary = "变更门店营业状态")
    public ApiResult<Void> updateStatus(
            @Parameter(description = "门店ID", example = "1") @PathVariable("storeId") Long storeId,
            @Valid @RequestBody StoreStatusCmd cmd) {
        storeService.updateBusinessStatus(storeId, cmd.status(), cmd.reason(), cmd.operatorEmpId());
        return ApiResult.ok();
    }

    @GetMapping("/stores/{storeId}:license-check")
    @PreAuthorize("hasAnyAuthority('store:store', 'store:license')")
    @Operation(summary = "门店齐证检查（缺证与到期预警）")
    public ApiResult<LicenseCheckVO> licenseCheck(
            @Parameter(description = "门店ID", example = "1") @PathVariable("storeId") Long storeId,
            @Parameter(description = "业务日期 yyyy-MM-dd，缺省取当天", example = "2026-12-01")
            @RequestParam(value = "bizDate", required = false, defaultValue = "2026-12-01")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bizDate) {
        return ApiResult.ok(storeService.checkLicenses(storeId, bizDate));
    }
}