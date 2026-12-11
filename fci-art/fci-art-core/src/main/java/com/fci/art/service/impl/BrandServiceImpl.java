package com.fci.art.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.art.dto.BrandSaveCmd;
import com.fci.art.dto.BrandVO;
import com.fci.art.entity.TBrand;
import com.fci.art.repository.BrandRepository;
import com.fci.art.service.BrandService;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * 品牌实现（REQ-PROD-001）。
 *
 * <p>供应商归属（supplier_id）为逻辑外键，跨域校验见 fci-art/docs/api-contract.md
 * TODO(PUR 供应商域)。</p>
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class BrandServiceImpl implements BrandService {

	private final BrandRepository brandRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long save(BrandSaveCmd cmd) {
		TBrand brand;
		if (cmd.getId() == null) {
			brandRepository.findByBrandName(cmd.getBrandName()).ifPresent(existing -> {
				throw new BizException(ErrorCode.COMMON_409, "品牌名称已存在：" + cmd.getBrandName());
			});
			brand = new TBrand();
			Instant now = Instant.now();
			brand.setCreateTime(now);
			brand.setUpdateTime(now);
			brand.setIsDeleted((byte) 0);
		}
		else {
			brand = brandRepository.findById(cmd.getId())
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "品牌不存在"));
		}
		// TODO(PUR 供应商域)：supplierId 非空时经 RemotePurchaseService.getSupplier 校验存在且合作中
		brand.setBrandName(cmd.getBrandName());
		brand.setLogoUrl(cmd.getLogoUrl());
		brand.setSupplierId(cmd.getSupplierId());
		brand.setIsOwn(cmd.getIsOwn() == null ? (byte) 0 : cmd.getIsOwn().byteValue());
		brand.setSortOrder(cmd.getSortOrder() == null ? 0 : cmd.getSortOrder());
		brand.setStatus(cmd.getStatus() == null ? (byte) 1 : cmd.getStatus().byteValue());
		brand.setUpdateTime(Instant.now());
		brandRepository.save(brand);
		return brand.getId();
	}

	@Override
	public BrandVO getById(Long id) {
		return toVO(brandRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "品牌不存在")));
	}

	@Override
	public List<BrandVO> list(String keyword, Byte status) {
		List<TBrand> brands;
		if (StrUtil.isNotBlank(keyword)) {
			brands = brandRepository.findByBrandNameContaining(keyword.trim());
		}
		else if (status != null) {
			brands = brandRepository.findByStatus(status);
		}
		else {
			brands = brandRepository.findAll();
		}
		if (status != null && StrUtil.isNotBlank(keyword)) {
			brands = brands.stream().filter(b -> status.equals(b.getStatus())).toList();
		}
		return brands.stream().map(this::toVO).toList();
	}

	private BrandVO toVO(TBrand brand) {
		BrandVO vo = new BrandVO();
		vo.setId(brand.getId());
		vo.setBrandName(brand.getBrandName());
		vo.setLogoUrl(brand.getLogoUrl());
		vo.setSupplierId(brand.getSupplierId());
		vo.setIsOwn(brand.getIsOwn());
		vo.setSortOrder(brand.getSortOrder());
		vo.setStatus(brand.getStatus());
		vo.setCreateTime(brand.getCreateTime());
		vo.setUpdateTime(brand.getUpdateTime());
		return vo;
	}

}
