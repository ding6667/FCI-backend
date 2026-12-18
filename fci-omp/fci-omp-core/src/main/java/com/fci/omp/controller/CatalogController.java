package com.fci.omp.controller;

import com.fci.common.api.ApiResult;
import com.fci.omp.dto.vo.CatalogItemVO;
import com.fci.omp.service.CatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Tag(name = "线上目录")
public class CatalogController {

    private final CatalogService catalogService;

    @GetMapping("/catalog")
    @Operation(summary = "线上可售目录", description = "聚合 ART 可售 SKU 与本地渠道可售量；ART 不可达降级为空列表")
    public ApiResult<List<CatalogItemVO>> catalog(
            @Parameter(description = "门店ID", example = "1")
            @RequestParam("storeId") Long storeId,
            @Parameter(description = "品类ID，空为全部", example = "1")
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @Parameter(description = "页码", example = "1")
            @RequestParam(value = "pageNo", required = false, defaultValue = "1") Integer pageNo,
            @Parameter(description = "每页条数", example = "20")
            @RequestParam(value = "pageSize", required = false, defaultValue = "20") Integer pageSize) {
        return ApiResult.ok(catalogService.listCatalog(storeId, categoryId, pageNo, pageSize));
    }
}