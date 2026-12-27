package com.fci.art.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.art.constant.ArtConstants;
import com.fci.art.dto.ProductSaveCmd;
import com.fci.art.dto.ProductVO;
import com.fci.art.entity.TBrand;
import com.fci.art.entity.TCategory;
import com.fci.art.entity.TProduct;
import com.fci.art.repository.BrandRepository;
import com.fci.art.repository.CategoryRepository;
import com.fci.art.repository.ProductRepository;
import com.fci.art.service.ArtChangeLogService;
import com.fci.art.service.ProductService;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 商品 SPU 实现（REQ-PROD-001/006/007，UC-ART-001/009 四态状态机）。
 *
 * <p>状态机：草稿→在库→销售中→已下架；已下架可重新上架（ART_004 阻断非法流转）。</p>
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

	private static final Set<Byte> VALID_STATUS = Set.of(ArtConstants.STATUS_DRAFT, ArtConstants.STATUS_IN_STOCK,
			ArtConstants.STATUS_ON_SALE, ArtConstants.STATUS_OFF_SHELF);

	private final ProductRepository productRepository;

	private final CategoryRepository categoryRepository;

	private final BrandRepository brandRepository;

	private final ArtChangeLogService artChangeLogService;

	private final JdbcTemplate jdbcTemplate;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long save(ProductSaveCmd cmd) {
		TCategory category = categoryRepository.findById(cmd.getCategoryId())
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "分类不存在：" + cmd.getCategoryId()));
		if (category.getStatus() != ArtConstants.CATEGORY_ENABLED) {
			throw new BizException(ErrorCode.COMMON_409, "分类已停用，不得挂商品");
		}
		TProduct product;
		Map<String, Object> before = null;
		if (cmd.getId() == null) {
			productRepository.findByProductCode(cmd.getProductCode()).ifPresent(existing -> {
				throw new BizException(ArtConstants.ERR_PRODUCT_CODE_EXISTS, "商品编码已存在：" + cmd.getProductCode());
			});
			product = new TProduct();
			Instant now = Instant.now();
			product.setCreateTime(now);
			product.setUpdateTime(now);
			product.setIsDeleted((byte) 0);
		}
		else {
			product = productRepository.findById(cmd.getId())
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "商品不存在"));
			before = snapshotOf(product);
		}
		Byte status = cmd.getStatus() == null ? ArtConstants.STATUS_DRAFT : cmd.getStatus().byteValue();
		if (!VALID_STATUS.contains(status)) {
			throw new BizException(ArtConstants.ERR_PRODUCT_STATUS_INVALID, "商品状态非法：" + status);
		}
		product.setCategoryId(cmd.getCategoryId());
		product.setBrandId(cmd.getBrandId() == null ? 0L : cmd.getBrandId());
		product.setProductCode(cmd.getProductCode());
		product.setProductName(cmd.getProductName());
		product.setPinyinCode(cmd.getPinyinCode());
		product.setOrigin(cmd.getOrigin());
		product.setStorageCondition(cmd.getStorageCondition());
		product.setDefaultGrade(cmd.getDefaultGrade());
		product.setIsFresh(cmd.getIsFresh() == null ? (byte) 1 : cmd.getIsFresh().byteValue());
		product.setShelfLifeDays(cmd.getShelfLifeDays());
		product.setFoodCertFlag(cmd.getFoodCertFlag() == null ? (byte) 0 : cmd.getFoodCertFlag().byteValue());
		product.setDescription(cmd.getDescription());
		product.setMainImageUrl(cmd.getMainImageUrl());
		product.setStatus(status);
		product.setUpdateTime(Instant.now());
		productRepository.save(product);
		if (before != null) {
			artChangeLogService.recordDiff("PRODUCT", product.getId(), null, before, snapshotOf(product), "商品档案变更");
		}
		return product.getId();
	}

	private Map<String, Object> snapshotOf(TProduct product) {
		Map<String, Object> snapshot = new LinkedHashMap<>();
		snapshot.put("productName", product.getProductName());
		snapshot.put("categoryId", product.getCategoryId());
		snapshot.put("brandId", product.getBrandId());
		snapshot.put("pinyinCode", product.getPinyinCode());
		snapshot.put("status", product.getStatus());
		return snapshot;
	}

	@Override
	public ProductVO getById(Long id) {
		return toVO(productRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "商品不存在")));
	}

	@Override
	public Page<ProductVO> list(Long categoryId, Byte status, String keyword, int page, int size) {
		PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.max(size, 1),
				Sort.by(Sort.Direction.DESC, "createTime"));
		Page<TProduct> data;
		if (categoryId != null) {
			data = productRepository.findByCategoryId(categoryId, pageRequest);
		}
		else if (status != null) {
			data = productRepository.findByStatus(status, pageRequest);
		}
		else if (StrUtil.isNotBlank(keyword)) {
			data = productRepository.findByProductNameContaining(keyword.trim(), pageRequest);
		}
		else {
			data = productRepository.findAll(pageRequest);
		}
		return data.map(this::toVO);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void onStock(Long id) {
		TProduct product = requireProduct(id);
		requireTransition(product, ArtConstants.STATUS_DRAFT, ArtConstants.STATUS_IN_STOCK, "入库");
		product.setStatus(ArtConstants.STATUS_IN_STOCK);
		product.setUpdateTime(Instant.now());
		productRepository.save(product);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void onShelf(Long id) {
		TProduct product = requireProduct(id);
		if (product.getStatus() != ArtConstants.STATUS_IN_STOCK && product.getStatus() != ArtConstants.STATUS_OFF_SHELF) {
			throw new BizException(ArtConstants.ERR_PRODUCT_STATUS_INVALID, "仅「在库」或「已下架」商品可上架，当前：" + product.getStatus());
		}
		product.setStatus(ArtConstants.STATUS_ON_SALE);
		product.setUpdateTime(Instant.now());
		productRepository.save(product);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void offShelf(Long id, String reason) {
		TProduct product = requireProduct(id);
		requireTransition(product, ArtConstants.STATUS_ON_SALE, ArtConstants.STATUS_OFF_SHELF, "下架");
		Integer inTransit = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM oms_order o JOIN oms_order_item i ON i.order_id=o.id "
						+ "JOIN art_sku s ON s.id=i.sku_id WHERE s.product_id=? AND o.is_deleted=0 "
						+ "AND o.status IN (1,2,3,4,5)", Integer.class, id);
		if (inTransit != null && inTransit > 0) {
			throw new BizException(ArtConstants.ERR_PRODUCT_STATUS_INVALID,
					"商品存在 " + inTransit + " 条在途订单，禁止直接下架；请先处理在途订单或记录强制下架原因");
		}
		product.setStatus(ArtConstants.STATUS_OFF_SHELF);
		product.setUpdateTime(Instant.now());
		productRepository.save(product);
		artChangeLogService.record("PRODUCT", id, null, "status", String.valueOf(ArtConstants.STATUS_ON_SALE),
				String.valueOf(ArtConstants.STATUS_OFF_SHELF), reason);
	}

	private TProduct requireProduct(Long id) {
		return productRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "商品不存在"));
	}

	private void requireTransition(TProduct product, Byte from, Byte to, String action) {
		if (product.getStatus() != from) {
			throw new BizException(ArtConstants.ERR_PRODUCT_STATUS_INVALID,
					action + "仅限「状态" + from + "」商品，当前：" + product.getStatus());
		}
	}

	private ProductVO toVO(TProduct product) {
		ProductVO vo = new ProductVO();
		vo.setId(product.getId());
		vo.setCategoryId(product.getCategoryId());
		categoryRepository.findById(product.getCategoryId()).ifPresent(c -> vo.setCategoryName(c.getCategoryName()));
		vo.setBrandId(product.getBrandId());
		if (product.getBrandId() != null && product.getBrandId() != 0) {
			vo.setBrandName(brandRepository.findById(product.getBrandId()).map(TBrand::getBrandName).orElse(null));
		}
		vo.setProductCode(product.getProductCode());
		vo.setProductName(product.getProductName());
		vo.setPinyinCode(product.getPinyinCode());
		vo.setOrigin(product.getOrigin());
		vo.setStorageCondition(product.getStorageCondition());
		vo.setDefaultGrade(product.getDefaultGrade());
		vo.setIsFresh(product.getIsFresh());
		vo.setShelfLifeDays(product.getShelfLifeDays());
		vo.setFoodCertFlag(product.getFoodCertFlag());
		vo.setDescription(product.getDescription());
		vo.setMainImageUrl(product.getMainImageUrl());
		vo.setStatus(product.getStatus());
		vo.setCreateTime(product.getCreateTime());
		vo.setUpdateTime(product.getUpdateTime());
		return vo;
	}

}
