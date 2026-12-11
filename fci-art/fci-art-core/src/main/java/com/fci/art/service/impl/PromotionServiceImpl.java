package com.fci.art.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.art.constant.ArtConstants;
import com.fci.art.dto.PromotionSaveCmd;
import com.fci.art.dto.PromotionVO;
import com.fci.art.entity.TPromotion;
import com.fci.art.repository.PromotionRepository;
import com.fci.art.service.PromotionService;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 促销活动实现（BR-04/06）。
 *
 * <p>状态机：草稿→待开始→进行中→已结束（时间窗口驱动）/已终止（人工）。预算与审批见
 * fci-art/docs/api-contract.md（TODO(employee 审批中心)）。</p>
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class PromotionServiceImpl implements PromotionService {

	private static final DateTimeFormatter PROMO_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

	private final PromotionRepository promotionRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long save(PromotionSaveCmd cmd) {
		if (!cmd.getEndTime().isAfter(cmd.getStartTime())) {
			throw new BizException(ErrorCode.COMMON_400, "活动结束时间必须晚于开始时间");
		}
		TPromotion promo;
		if (cmd.getId() == null) {
			promo = new TPromotion();
			Instant now = Instant.now();
			promo.setCreateTime(now);
			promo.setUpdateTime(now);
			promo.setIsDeleted((byte) 0);
		}
		else {
			promo = promotionRepository.findById(cmd.getId())
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "促销活动不存在"));
		}
		String promoNo = cmd.getPromoNo();
		if (StrUtil.isBlank(promoNo)) {
			promoNo = "P" + LocalDateTime.now(ZoneId.of("Asia/Shanghai")).format(PROMO_NO_FMT)
					+ String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
		}
		final String no = promoNo;
		promotionRepository.findByPromoNo(no).ifPresent(existing -> {
			if (!existing.getId().equals(cmd.getId())) {
				throw new BizException(ErrorCode.COMMON_409, "活动编号已存在：" + no);
			}
		});
		Byte status = cmd.getStatus() == null ? ArtConstants.PROMO_DRAFT : cmd.getStatus().byteValue();
		promo.setPromoNo(no);
		promo.setPromoName(cmd.getPromoName());
		promo.setPromoType(cmd.getPromoType() == null ? null : cmd.getPromoType().byteValue());
		promo.setRuleJson(cmd.getRuleJson());
		promo.setStackRule(cmd.getStackRule());
		promo.setScopeType(cmd.getScopeType() == null ? (byte) 1 : cmd.getScopeType().byteValue());
		promo.setScopeJson(cmd.getScopeJson());
		promo.setStartTime(cmd.getStartTime());
		promo.setEndTime(cmd.getEndTime());
		promo.setBudgetAmount(cmd.getBudgetAmount());
		promo.setUsedAmount(promo.getUsedAmount() == null ? java.math.BigDecimal.ZERO : promo.getUsedAmount());
		promo.setApprovalId(cmd.getApprovalId());
		promo.setStatus(status);
		promo.setUpdateTime(Instant.now());
		promotionRepository.save(promo);
		return promo.getId();
	}

	@Override
	public PromotionVO getById(Long id) {
		return toVO(promotionRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "促销活动不存在")));
	}

	@Override
	public Page<PromotionVO> list(Byte status, int page, int size) {
		PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.max(size, 1),
				Sort.by(Sort.Direction.DESC, "createTime"));
		Page<TPromotion> data = status == null ? promotionRepository.findAll(pageRequest)
				: promotionRepository.findByStatus(status, pageRequest);
		return data.map(this::toVO);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void start(Long id) {
		TPromotion promo = promotionRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "促销活动不存在"));
		if (promo.getStatus() != ArtConstants.PROMO_DRAFT && promo.getStatus() != ArtConstants.PROMO_PENDING) {
			throw new BizException(ArtConstants.ERR_PROMO_STATUS_INVALID, "仅「草稿」或「待开始」活动可启动");
		}
		promo.setStatus(ArtConstants.PROMO_RUNNING);
		promo.setUpdateTime(Instant.now());
		promotionRepository.save(promo);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void stop(Long id) {
		TPromotion promo = promotionRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "促销活动不存在"));
		if (promo.getStatus() != ArtConstants.PROMO_RUNNING && promo.getStatus() != ArtConstants.PROMO_PENDING) {
			throw new BizException(ArtConstants.ERR_PROMO_STATUS_INVALID, "仅「进行中」或「待开始」活动可终止");
		}
		promo.setStatus(ArtConstants.PROMO_STOPPED);
		promo.setUpdateTime(Instant.now());
		promotionRepository.save(promo);
	}

	private PromotionVO toVO(TPromotion promo) {
		PromotionVO vo = new PromotionVO();
		vo.setId(promo.getId());
		vo.setPromoNo(promo.getPromoNo());
		vo.setPromoName(promo.getPromoName());
		vo.setPromoType(promo.getPromoType());
		vo.setRuleJson(promo.getRuleJson());
		vo.setStackRule(promo.getStackRule());
		vo.setScopeType(promo.getScopeType());
		vo.setScopeJson(promo.getScopeJson());
		vo.setStartTime(promo.getStartTime());
		vo.setEndTime(promo.getEndTime());
		vo.setBudgetAmount(promo.getBudgetAmount());
		vo.setUsedAmount(promo.getUsedAmount());
		vo.setApprovalId(promo.getApprovalId());
		vo.setStatus(promo.getStatus());
		vo.setCreateTime(promo.getCreateTime());
		return vo;
	}

}
