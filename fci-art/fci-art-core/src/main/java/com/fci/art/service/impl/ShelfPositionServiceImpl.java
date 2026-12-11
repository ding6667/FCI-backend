package com.fci.art.service.impl;

import com.fci.art.constant.ArtConstants;
import com.fci.art.dto.ShelfPositionSaveCmd;
import com.fci.art.dto.ShelfPositionVO;
import com.fci.art.entity.TShelfPosition;
import com.fci.art.entity.TSku;
import com.fci.art.repository.ShelfPositionRepository;
import com.fci.art.repository.SkuRepository;
import com.fci.art.service.ShelfPositionService;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * 陈列位实现（BR-11）。
 *
 * <p>门店归属校验见 fci-art/docs/api-contract.md TODO(STORE 门店域)。</p>
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class ShelfPositionServiceImpl implements ShelfPositionService {

	private final ShelfPositionRepository shelfPositionRepository;

	private final SkuRepository skuRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long save(ShelfPositionSaveCmd cmd) {
		TShelfPosition position;
		if (cmd.getId() == null) {
			shelfPositionRepository.findByPositionCode(cmd.getPositionCode()).ifPresent(existing -> {
				throw new BizException(ArtConstants.ERR_SHELF_POSITION_EXISTS, "陈列位编码已存在：" + cmd.getPositionCode());
			});
			position = new TShelfPosition();
			Instant now = Instant.now();
			position.setCreateTime(now);
			position.setUpdateTime(now);
			position.setIsDeleted((byte) 0);
		}
		else {
			position = shelfPositionRepository.findById(cmd.getId())
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "陈列位不存在"));
		}
		// TODO(STORE 门店域)：storeId 经 RemoteStoreService.brief 校验存在且营业中
		position.setStoreId(cmd.getStoreId());
		position.setSkuId(cmd.getSkuId());
		position.setPositionCode(cmd.getPositionCode());
		position.setAreaCode(cmd.getAreaCode());
		position.setShelfNo(cmd.getShelfNo());
		position.setLayerNo(cmd.getLayerNo() == null ? 1 : cmd.getLayerNo());
		position.setColumnNo(cmd.getColumnNo() == null ? 1 : cmd.getColumnNo());
		position.setTempZone(cmd.getTempZone());
		position.setCapacity(cmd.getCapacity());
		position.setBindTime(position.getSkuId() == null ? position.getBindTime() : Instant.now());
		position.setStatus(cmd.getStatus() == null
				? (cmd.getSkuId() == null ? ArtConstants.SHELF_EMPTY : ArtConstants.SHELF_BOUND)
				: cmd.getStatus().byteValue());
		position.setUpdateTime(Instant.now());
		shelfPositionRepository.save(position);
		return position.getId();
	}

	@Override
	public ShelfPositionVO getById(Long id) {
		return toVO(shelfPositionRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "陈列位不存在")));
	}

	@Override
	public List<ShelfPositionVO> listByStore(Long storeId) {
		return shelfPositionRepository.findByStoreId(storeId).stream().map(this::toVO).toList();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void bindSku(Long id, Long skuId) {
		TShelfPosition position = shelfPositionRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "陈列位不存在"));
		if (position.getStatus() == ArtConstants.SHELF_DISABLED) {
			throw new BizException(ErrorCode.COMMON_409, "陈列位已停用，不得绑定");
		}
		TSku sku = skuRepository.findById(skuId)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "SKU不存在：" + skuId));
		if (sku.getStatus() == ArtConstants.STATUS_OFF_SHELF) {
			throw new BizException(ErrorCode.COMMON_409, "SKU 已下架，不得绑定陈列位");
		}
		position.setSkuId(skuId);
		position.setBindTime(Instant.now());
		position.setStatus(ArtConstants.SHELF_BOUND);
		position.setUpdateTime(Instant.now());
		shelfPositionRepository.save(position);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void unbind(Long id) {
		TShelfPosition position = shelfPositionRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "陈列位不存在"));
		position.setSkuId(null);
		position.setStatus(ArtConstants.SHELF_EMPTY);
		position.setUpdateTime(Instant.now());
		shelfPositionRepository.save(position);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void disable(Long id) {
		TShelfPosition position = shelfPositionRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "陈列位不存在"));
		if (position.getSkuId() != null) {
			throw new BizException(ErrorCode.COMMON_409, "陈列位仍绑定 SKU，请先解绑");
		}
		position.setStatus(ArtConstants.SHELF_DISABLED);
		position.setUpdateTime(Instant.now());
		shelfPositionRepository.save(position);
	}

	private ShelfPositionVO toVO(TShelfPosition position) {
		ShelfPositionVO vo = new ShelfPositionVO();
		vo.setId(position.getId());
		vo.setStoreId(position.getStoreId());
		vo.setSkuId(position.getSkuId());
		if (position.getSkuId() != null) {
			skuRepository.findById(position.getSkuId()).ifPresent(s -> vo.setSkuName(s.getSkuCode()));
		}
		vo.setPositionCode(position.getPositionCode());
		vo.setAreaCode(position.getAreaCode());
		vo.setShelfNo(position.getShelfNo());
		vo.setLayerNo(position.getLayerNo());
		vo.setColumnNo(position.getColumnNo());
		vo.setTempZone(position.getTempZone());
		vo.setCapacity(position.getCapacity());
		vo.setBindTime(position.getBindTime());
		vo.setStatus(position.getStatus());
		vo.setCreateTime(position.getCreateTime());
		return vo;
	}

}
