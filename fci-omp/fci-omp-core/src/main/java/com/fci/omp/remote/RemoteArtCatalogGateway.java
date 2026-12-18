package com.fci.omp.remote;

import com.fci.art.api.RemoteArtService;
import com.fci.art.api.SkuInfoVO;
import com.fci.common.api.ApiResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * ART 可售目录远程调用门面：统一封装跨域容错降级。
 *
 * <p>ART 不可达、返回失败或异常时降级为空列表并 {@code log.warn}，不阻断本地目录查询。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RemoteArtCatalogGateway {

    private final RemoteArtService remoteArtService;

    public List<SkuInfoVO> listSellable(Long storeId, Long categoryId, Integer pageNo, Integer pageSize) {
        try {
            ApiResult<List<SkuInfoVO>> result = remoteArtService.listSellable(storeId, categoryId, pageNo, pageSize);
            if (result == null || !ApiResult.SUCCESS_CODE.equals(result.getCode()) || result.getData() == null) {
                log.warn("ART 可售目录返回异常，降级为空列表: storeId={}, categoryId={}, code={}",
                        storeId, categoryId, result == null ? null : result.getCode());
                return List.of();
            }
            return result.getData();
        } catch (RuntimeException e) {
            log.warn("调用 ART 可售目录失败，降级为空列表: storeId={}, categoryId={}", storeId, categoryId, e);
            return List.of();
        }
    }
}