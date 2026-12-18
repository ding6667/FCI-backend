package com.fci.omp.service.impl;

import com.fci.art.api.SkuInfoVO;
import com.fci.omp.dto.vo.CatalogItemVO;
import com.fci.omp.entity.ChannelAlloc;
import com.fci.omp.remote.RemoteArtCatalogGateway;
import com.fci.omp.repository.ChannelAllocRepository;
import com.fci.omp.service.CatalogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 线上目录聚合实现：ART 提供可售 SKU，本地渠道可售量按 {@link ChannelAlloc#getSellableQty()}
 * 按门店汇总后叠加；渠道可售量取不到时置 0，不阻断。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CatalogServiceImpl implements CatalogService {

    private static final BigDecimal ZERO = new BigDecimal("0.000");

    private final RemoteArtCatalogGateway remoteArtCatalogGateway;

    private final ChannelAllocRepository channelAllocRepository;

    @Override
    public List<CatalogItemVO> listCatalog(Long storeId, Long categoryId, Integer pageNo, Integer pageSize) {
        List<SkuInfoVO> skus = remoteArtCatalogGateway.listSellable(storeId, categoryId, pageNo, pageSize);
        if (skus.isEmpty()) {
            return List.of();
        }
        Map<Long, BigDecimal> sellableBySku = loadStoreSellable(storeId);
        return skus.stream()
                .map(sku -> toItem(sku, sellableBySku.getOrDefault(sku.getSkuId(), ZERO)))
                .toList();
    }

    private Map<Long, BigDecimal> loadStoreSellable(Long storeId) {
        if (storeId == null) {
            return Map.of();
        }
        try {
            Specification<ChannelAlloc> spec = (root, query, cb) -> cb.equal(root.get("storeId"), storeId);
            return channelAllocRepository.findAll(spec).stream()
                    .filter(alloc -> alloc.getSkuId() != null)
                    .collect(Collectors.toMap(ChannelAlloc::getSkuId,
                            alloc -> zero(alloc.getSellableQty()), BigDecimal::add));
        } catch (RuntimeException e) {
            log.warn("叠加本地渠道可售量失败，按 0 处理: storeId={}", storeId, e);
            return Map.of();
        }
    }

    private CatalogItemVO toItem(SkuInfoVO sku, BigDecimal sellableQty) {
        CatalogItemVO vo = new CatalogItemVO();
        vo.setSkuId(sku.getSkuId());
        vo.setSkuName(sku.getSkuName());
        vo.setUnitPrice(sku.getUnitPrice());
        vo.setSpec(sku.getSpec());
        vo.setStatus(sku.getStatus());
        vo.setWeighType(sku.getWeighType());
        vo.setSellableQty(sellableQty);
        return vo;
    }

    private BigDecimal zero(BigDecimal value) {
        return value == null ? ZERO : value;
    }
}