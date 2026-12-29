package com.fci.art.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.art.api.SkuInfoVO;
import com.fci.art.constant.ArtConstants;
import com.fci.art.dto.SkuSaveCmd;
import com.fci.art.dto.SkuVO;
import com.fci.art.entity.TCategory;
import com.fci.art.entity.TProduct;
import com.fci.art.entity.TSku;
import com.fci.art.repository.CategoryRepository;
import com.fci.art.repository.ProductRepository;
import com.fci.art.repository.SkuRepository;
import com.fci.art.service.SkuService;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * SKU 实现（REQ-PROD-001/004/005，BR-02 皮重规则、BR-08 定级、BR-14 成本保护线）。
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class SkuServiceImpl implements SkuService {

	private final SkuRepository skuRepository;

	private final ProductRepository productRepository;

	private final CategoryRepository categoryRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long save(SkuSaveCmd cmd) {
		TProduct product = productRepository.findById(cmd.getProductId())
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "商品不存在：" + cmd.getProductId()));
		TSku sku;
		if (cmd.getId() == null) {
			sku = new TSku();
			Instant now = Instant.now();
			sku.setCreateTime(now);
			sku.setUpdateTime(now);
			sku.setIsDeleted((byte) 0);
		}
		else {
			sku = skuRepository.findById(cmd.getId())
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "SKU不存在"));
		}
		String skuCode = cmd.getSkuCode();
		if (StrUtil.isBlank(skuCode)) {
			// SKU编码＝FRUIT+品类码+商品ID+序号（DI-02）
			String categoryCode = categoryRepository.findById(product.getCategoryId())
				.map(TCategory::getCategoryCode)
				.orElse("GEN");
			skuCode = "FRUIT" + categoryCode + "-" + product.getId() + "-" + (skuRepository.countByProductId(product.getId()) + 1);
		}
		final String code = skuCode;
		skuRepository.findBySkuCode(code).ifPresent(existing -> {
			if (!existing.getId().equals(cmd.getId())) {
				throw new BizException(ArtConstants.ERR_SKU_CODE_EXISTS, "SKU编码已存在：" + code);
			}
		});
		if (StrUtil.isNotBlank(cmd.getBarcode())) {
			skuRepository.findByBarcode(cmd.getBarcode()).ifPresent(existing -> {
				if (!existing.getId().equals(cmd.getId())) {
					throw new BizException(ArtConstants.ERR_SKU_CODE_EXISTS, "条码已存在：" + cmd.getBarcode());
				}
			});
		}
		// BR-14：标准售价不得低于成本价（成本保护线）
		BigDecimal costPrice = cmd.getCostPrice() == null ? BigDecimal.ZERO : cmd.getCostPrice();
		if (cmd.getPrice().compareTo(costPrice) < 0) {
			throw new BizException(ArtConstants.ERR_PRICE_BELOW_COST, "标准售价低于成本价（BR-14 成本保护线）");
		}
		if (cmd.getMemberPrice() != null && cmd.getMemberPrice().compareTo(costPrice) < 0) {
			throw new BizException(ArtConstants.ERR_PRICE_BELOW_COST, "会员价低于成本价（BR-14 成本保护线）");
		}
		sku.setProductId(cmd.getProductId());
		sku.setSkuCode(code);
		sku.setBarcode(cmd.getBarcode());
		sku.setSpecJson(cmd.getSpecJson());
		sku.setWeighType(cmd.getWeighType() == null ? ArtConstants.WEIGH_TYPE_BY_WEIGHT : cmd.getWeighType().byteValue());
		sku.setSaleUnit(StrUtil.blankToDefault(cmd.getSaleUnit(), "500g"));
		sku.setTareWeight(cmd.getTareWeight() == null ? BigDecimal.ZERO : cmd.getTareWeight());
		sku.setPkgWeight(cmd.getPkgWeight());
		sku.setGrade(cmd.getGrade());
		sku.setShelfLifeDays(cmd.getShelfLifeDays());
		sku.setPrice(cmd.getPrice());
		sku.setCostPrice(costPrice);
		sku.setMemberPrice(cmd.getMemberPrice());
		sku.setSafetyQty(cmd.getSafetyQty() == null ? BigDecimal.ZERO : cmd.getSafetyQty());
		sku.setStockThreshold(cmd.getStockThreshold() == null ? 10 : cmd.getStockThreshold());
		sku.setMinOrderQty(cmd.getMinOrderQty());
		sku.setOnlineFlag(cmd.getOnlineFlag() == null ? (byte) 1 : cmd.getOnlineFlag().byteValue());
		sku.setStatus(cmd.getStatus() == null ? ArtConstants.STATUS_DRAFT : cmd.getStatus().byteValue());
		sku.setUpdateTime(Instant.now());
		skuRepository.save(sku);
		return sku.getId();
	}

	@Override
	public SkuVO getById(Long id) {
		return toVO(skuRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "SKU不存在")));
	}

	@Override
	public List<SkuVO> listByProduct(Long productId) {
		return skuRepository.findByProductId(productId).stream().map(this::toVO).toList();
	}

	@Override
	public List<SkuVO> listOnSale(Integer pageNo, Integer pageSize) {
		int page = normalizePage(pageNo);
		int size = normalizeSize(pageSize);
		List<TProduct> products = productRepository.findByStatusAndIsDeleted(ArtConstants.STATUS_ON_SALE, (byte) 0);
		if (products.isEmpty()) {
			return List.of();
		}
		Map<Long, TProduct> productMap = products.stream()
			.collect(Collectors.toMap(TProduct::getId, p -> p, (a, b) -> a));
		Page<TSku> skuPage = skuRepository.findByProductIdInAndStatusAndOnlineFlagAndIsDeleted(
				productMap.keySet().stream().toList(), ArtConstants.STATUS_ON_SALE, (byte) 1, (byte) 0,
				PageRequest.of(page - 1, size, Sort.by(Sort.Direction.ASC, "id")));
		return skuPage.getContent().stream().map(sku -> toVO(sku, productMap.get(sku.getProductId()))).toList();
	}

	@Override
	public List<SkuVO> listByCategory(Long storeId, Long categoryId, Integer pageNo, Integer pageSize) {
		// storeId 为门店上下文入参，SKU 目录为总部级共享档案，当前不参与分类过滤
		int page = normalizePage(pageNo);
		int size = normalizeSize(pageSize);
		List<Long> productIds = productRepository.findByCategoryId(categoryId).stream()
			.map(TProduct::getId)
			.toList();
		if (productIds.isEmpty()) {
			return List.of();
		}
		Page<TSku> skuPage = skuRepository.findByProductIdIn(productIds,
				PageRequest.of(page - 1, size, Sort.by(Sort.Direction.ASC, "id")));
		return skuPage.getContent().stream().map(this::toVO).toList();
	}

	@Override
	public List<SkuInfoVO> listSellable(Long storeId, Long categoryId, Integer pageNo, Integer pageSize) {
		// storeId 为门店上下文入参；线上可售目录按总部级 SKU 共享口径过滤（销售中且线上可见）
		int page = normalizePage(pageNo);
		int size = normalizeSize(pageSize);
		List<TProduct> products = categoryId == null
				? productRepository.findByStatusAndIsDeleted(ArtConstants.STATUS_ON_SALE, (byte) 0)
				: productRepository.findByCategoryIdAndStatusAndIsDeleted(categoryId, ArtConstants.STATUS_ON_SALE,
						(byte) 0);
		if (products.isEmpty()) {
			return List.of();
		}
		Map<Long, TProduct> productMap = products.stream()
			.collect(Collectors.toMap(TProduct::getId, p -> p, (a, b) -> a));
		Page<TSku> skuPage = skuRepository.findByProductIdInAndStatusAndOnlineFlagAndIsDeleted(
				productMap.keySet().stream().toList(), ArtConstants.STATUS_ON_SALE, (byte) 1, (byte) 0,
				PageRequest.of(page - 1, size, Sort.by(Sort.Direction.ASC, "id")));
		return skuPage.getContent().stream()
			.map(sku -> toSkuInfo(sku, productMap.get(sku.getProductId())))
			.toList();
	}

	private int normalizePage(Integer pageNo) {
		return pageNo == null || pageNo < 1 ? 1 : pageNo;
	}

	private int normalizeSize(Integer pageSize) {
		if (pageSize == null || pageSize < 1) {
			return 20;
		}
		return Math.min(pageSize, 200);
	}

	private SkuInfoVO toSkuInfo(TSku sku, TProduct product) {
		SkuInfoVO vo = new SkuInfoVO();
		vo.setSkuId(sku.getId());
		vo.setSkuName(product == null ? sku.getSkuCode() : product.getProductName() + " " + sku.getSkuCode());
		vo.setUnitPrice(sku.getPrice());
		vo.setSpec(sku.getSpecJson());
		vo.setStatus(sku.getStatus());
		vo.setWeighType(sku.getWeighType());
		vo.setShelfLifeDays(sku.getShelfLifeDays() != null ? sku.getShelfLifeDays()
				: (product == null ? null : product.getShelfLifeDays()));
		vo.setTempZone(product == null ? null : product.getStorageCondition());
		return vo;
	}

	@Override
	public boolean isSellable(Long skuId) {
		TSku sku = skuRepository.findById(skuId).orElse(null);
		if (sku == null || sku.getStatus() != ArtConstants.STATUS_ON_SALE) {
			return false;
		}
		TProduct product = productRepository.findById(sku.getProductId()).orElse(null);
		return product != null && product.getStatus() == ArtConstants.STATUS_ON_SALE;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void onShelf(Long id) {
		TSku sku = skuRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "SKU不存在"));
		TProduct product = productRepository.findById(sku.getProductId())
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "商品不存在"));
		if (product.getStatus() != ArtConstants.STATUS_ON_SALE) {
			throw new BizException(ArtConstants.ERR_PRODUCT_STATUS_INVALID, "商品未在销售中，SKU 不得上架");
		}
		if (sku.getStatus() != ArtConstants.STATUS_IN_STOCK && sku.getStatus() != ArtConstants.STATUS_OFF_SHELF) {
			throw new BizException(ArtConstants.ERR_PRODUCT_STATUS_INVALID, "仅「在库」或「已下架」SKU 可上架");
		}
		sku.setStatus(ArtConstants.STATUS_ON_SALE);
		sku.setUpdateTime(Instant.now());
		skuRepository.save(sku);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void offShelf(Long id) {
		TSku sku = skuRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "SKU不存在"));
		if (sku.getStatus() != ArtConstants.STATUS_ON_SALE) {
			throw new BizException(ArtConstants.ERR_PRODUCT_STATUS_INVALID, "仅「销售中」SKU 可下架");
		}
		sku.setStatus(ArtConstants.STATUS_OFF_SHELF);
		sku.setUpdateTime(Instant.now());
		skuRepository.save(sku);
	}

	private SkuVO toVO(TSku sku) {
		TProduct product = productRepository.findById(sku.getProductId()).orElse(null);
		return toVO(sku, product);
	}

	private SkuVO toVO(TSku sku, TProduct product) {
		SkuVO vo = new SkuVO();
		vo.setId(sku.getId());
		vo.setProductId(sku.getProductId());
		if (product != null) {
			vo.setProductName(product.getProductName());
			vo.setCategoryId(product.getCategoryId());
			categoryRepository.findById(product.getCategoryId())
				.ifPresent(c -> vo.setCategoryName(c.getCategoryName()));
			vo.setPinyinCode(StrUtil.blankToDefault(product.getPinyinCode(), ""));
			vo.setMainImageUrl(product.getMainImageUrl());
		}
		vo.setSkuCode(sku.getSkuCode());
		vo.setBarcode(sku.getBarcode());
		vo.setSpecJson(sku.getSpecJson());
		vo.setWeighType(sku.getWeighType());
		vo.setSaleUnit(sku.getSaleUnit());
		vo.setTareWeight(sku.getTareWeight());
		vo.setPkgWeight(sku.getPkgWeight());
		vo.setGrade(sku.getGrade());
		vo.setShelfLifeDays(sku.getShelfLifeDays());
		vo.setPrice(sku.getPrice());
		vo.setCostPrice(sku.getCostPrice());
		vo.setMemberPrice(sku.getMemberPrice());
		vo.setSafetyQty(sku.getSafetyQty());
		vo.setStockThreshold(sku.getStockThreshold());
		vo.setMinOrderQty(sku.getMinOrderQty());
		vo.setOnlineFlag(sku.getOnlineFlag());
		vo.setStatus(sku.getStatus());
		vo.setSellable(isSellable(sku.getId()));
		vo.setCreateTime(sku.getCreateTime());
		vo.setUpdateTime(sku.getUpdateTime());
		return vo;
	}

}
