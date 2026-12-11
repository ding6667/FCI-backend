package com.fci.art.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.art.constant.ArtConstants;
import com.fci.art.dto.CategorySaveCmd;
import com.fci.art.dto.CategoryVO;
import com.fci.art.entity.TCategory;
import com.fci.art.repository.CategoryRepository;
import com.fci.art.repository.ProductRepository;
import com.fci.art.service.CategoryService;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * 商品分类实现（REQ-PROD-002、BR-13 临期阈值按品类）。
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

	private static final int MAX_LEVEL = 4;

	private final CategoryRepository categoryRepository;

	private final ProductRepository productRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long save(CategorySaveCmd cmd) {
		TCategory category;
		if (cmd.getId() == null) {
			categoryRepository.findByCategoryCode(cmd.getCategoryCode()).ifPresent(existing -> {
				throw new BizException(ArtConstants.ERR_CATEGORY_CODE_EXISTS, "分类编码已存在：" + cmd.getCategoryCode());
			});
			category = new TCategory();
			Instant now = Instant.now();
			category.setCreateTime(now);
			category.setUpdateTime(now);
			category.setIsDeleted((byte) 0);
		}
		else {
			category = categoryRepository.findById(cmd.getId())
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "分类不存在"));
		}
		TCategory parent = null;
		if (cmd.getParentId() != null && cmd.getParentId() != 0) {
			parent = categoryRepository.findById(cmd.getParentId())
				.orElseThrow(() -> new BizException(ArtConstants.ERR_CATEGORY_TREE_INVALID, "父分类不存在：" + cmd.getParentId()));
			if (cmd.getId() != null && parent.getId().equals(cmd.getId())) {
				throw new BizException(ArtConstants.ERR_CATEGORY_TREE_INVALID, "父分类不能是自身");
			}
		}
		int level = parent == null ? 1 : parent.getLevelNo() + 1;
		if (level > MAX_LEVEL) {
			throw new BizException(ArtConstants.ERR_CATEGORY_TREE_INVALID, "分类层级超过上限：" + MAX_LEVEL);
		}
		category.setParentId(cmd.getParentId() == null ? 0L : cmd.getParentId());
		category.setCategoryName(cmd.getCategoryName());
		category.setCategoryCode(cmd.getCategoryCode());
		category.setLevelNo(level);
		category.setNearExpiryDays(cmd.getNearExpiryDays() == null ? 3 : cmd.getNearExpiryDays());
		category.setStorageType(cmd.getStorageType());
		category.setSortOrder(cmd.getSortOrder() == null ? 0 : cmd.getSortOrder());
		category.setStatus(cmd.getStatus() == null ? ArtConstants.CATEGORY_ENABLED : cmd.getStatus().byteValue());
		category.setUpdateTime(Instant.now());
		categoryRepository.save(category);
		// 物化路径依赖自增ID，保存后回写（BR-13 子树查询加速）
		category.setPath((parent == null ? "/" : parent.getPath()) + category.getId() + "/");
		categoryRepository.save(category);
		return category.getId();
	}

	@Override
	public CategoryVO getById(Long id) {
		return toVO(categoryRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "分类不存在")));
	}

	@Override
	public List<CategoryVO> listChildren(Long parentId) {
		Long pid = parentId == null ? 0L : parentId;
		return categoryRepository.findByParentId(pid).stream().map(this::toVO).toList();
	}

	@Override
	public List<CategoryVO> listByKeyword(String keyword) {
		if (StrUtil.isBlank(keyword)) {
			return categoryRepository.findAll().stream().map(this::toVO).toList();
		}
		return categoryRepository.findByCategoryNameContaining(keyword.trim()).stream().map(this::toVO).toList();
	}

	@Override
	public Integer nearExpiryDays(Long categoryId) {
		return categoryRepository.findById(categoryId)
			.map(TCategory::getNearExpiryDays)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "分类不存在"));
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void disable(Long id) {
		TCategory category = categoryRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "分类不存在"));
		if (categoryRepository.existsByParentId(id)) {
			throw new BizException(ErrorCode.COMMON_409, "存在子分类，不得停用");
		}
		if (!productRepository.findByCategoryId(id).isEmpty()) {
			throw new BizException(ErrorCode.COMMON_409, "分类下存在商品，不得停用");
		}
		category.setStatus(ArtConstants.CATEGORY_DISABLED);
		category.setUpdateTime(Instant.now());
		categoryRepository.save(category);
	}

	private CategoryVO toVO(TCategory category) {
		CategoryVO vo = new CategoryVO();
		vo.setId(category.getId());
		vo.setParentId(category.getParentId());
		vo.setCategoryName(category.getCategoryName());
		vo.setCategoryCode(category.getCategoryCode());
		vo.setLevelNo(category.getLevelNo());
		vo.setPath(category.getPath());
		vo.setNearExpiryDays(category.getNearExpiryDays());
		vo.setStorageType(category.getStorageType());
		vo.setSortOrder(category.getSortOrder());
		vo.setStatus(category.getStatus());
		vo.setCreateTime(category.getCreateTime());
		vo.setUpdateTime(category.getUpdateTime());
		return vo;
	}

}
