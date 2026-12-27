package com.fci.art.service.impl;

import com.fci.art.api.PriceCalcResultVO;
import com.fci.common.api.ApiResult;
import com.fci.crm.api.RemoteCrmService;
import com.fci.crm.dto.MemberDtos.MemberSnapshotVO;
import com.fci.art.constant.ArtConstants;
import com.fci.art.dto.PricePlanSaveCmd;
import com.fci.art.dto.PricePlanVO;
import com.fci.art.entity.TPricePlan;
import com.fci.art.entity.TProduct;
import com.fci.art.entity.TSku;
import com.fci.art.repository.PricePlanRepository;
import com.fci.art.repository.ProductRepository;
import com.fci.art.repository.SkuRepository;
import com.fci.art.service.ArtChangeLogService;
import com.fci.art.security.OperatorContext;
import com.fci.art.service.PricePlanService;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.employee.api.service.RemoteEmployeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/**
 * 价格方案实现（REQ-PROD-005/006，BR-04/05/06/14）。
 *
 * <p>
 * 取价链：生效价格方案（优先级小者先，门店/全店两档）→ SKU 会员价（memberId 非空）→ 标准售价。
 * 会员等级折扣与券叠加判定依赖 CRM（TODO(CRM 会员域)），临期折价批次有效性依赖 STK（TODO(STK 库存域)）。
 * </p>
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class PricePlanServiceImpl implements PricePlanService {

	private final PricePlanRepository pricePlanRepository;

	private final SkuRepository skuRepository;

	private final ProductRepository productRepository;

	private final ArtChangeLogService artChangeLogService;

	private final RemoteEmployeeService remoteEmployeeService;

	private final RemoteCrmService remoteCrmService;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long save(PricePlanSaveCmd cmd) {
		if (cmd.getEffectEnd() != null && cmd.getEffectStart() != null
				&& !cmd.getEffectEnd().isAfter(cmd.getEffectStart())) {
			throw new BizException(ArtConstants.ERR_PRICE_PLAN_INVALID, "生效结束时间必须晚于开始时间");
		}
		TSku sku = skuRepository.findById(cmd.getSkuId())
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "SKU不存在：" + cmd.getSkuId()));
		if (cmd.getPrice().compareTo(sku.getCostPrice() == null ? BigDecimal.ZERO : sku.getCostPrice()) < 0) {
			throw new BizException(ArtConstants.ERR_PRICE_BELOW_COST, "方案到手价低于成本价（BR-14 成本保护线）");
		}
		TPricePlan plan;
		BigDecimal beforePrice = null;
		Integer beforeStatus = null;
		if (cmd.getId() == null) {
			plan = new TPricePlan();
			Instant now = Instant.now();
			plan.setCreateTime(now);
			plan.setUpdateTime(now);
			plan.setIsDeleted((byte) 0);
		}
		else {
			plan = pricePlanRepository.findById(cmd.getId())
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "价格方案不存在"));
			beforePrice = plan.getPrice();
			beforeStatus = plan.getStatus() == null ? null : plan.getStatus().intValue();
		}
		// TODO(STK 库存域)：priceType=4 临期折价须校验 batchId 存在且未售罄
		// TODO(employee 审批中心)：改价超阈值须先审批，approvalId 由审批单回填
		Long operatorEmpId = cmd.getOperatorEmpId() != null ? cmd.getOperatorEmpId() : OperatorContext.currentEmpId();
		if (operatorEmpId == null) {
			throw new BizException(ErrorCode.COMMON_401, "未登录，无法确定维护人");
		}
		plan.setSkuId(cmd.getSkuId());
		plan.setStoreId(cmd.getStoreId() == null ? 0L : cmd.getStoreId());
		plan.setBatchId(cmd.getBatchId());
		plan.setPromoId(cmd.getPromoId());
		plan.setPriceType(cmd.getPriceType() == null ? null : cmd.getPriceType().byteValue());
		plan.setPrice(cmd.getPrice());
		plan.setDiscountRate(cmd.getDiscountRate());
		plan.setEffectStart(cmd.getEffectStart());
		plan.setEffectEnd(cmd.getEffectEnd());
		plan.setStackable(cmd.getStackable() == null ? (byte) 0 : cmd.getStackable().byteValue());
		plan.setPriority(cmd.getPriority() == null ? 1 : cmd.getPriority());
		plan.setApprovalId(cmd.getApprovalId());
		plan.setOperatorEmpId(operatorEmpId);
		// 改价超 20% 必须提供已通过的审批单（BR-14 成本保护/审批留痕）
		if (beforePrice != null && beforePrice.signum() > 0 && plan.getPrice() != null) {
			boolean needApproval = plan.getPrice().subtract(beforePrice).abs()
					.compareTo(beforePrice.multiply(new BigDecimal("0.20"))) > 0;
			if (needApproval) {
				if (cmd.getApprovalId() == null) {
					throw new BizException(ArtConstants.ERR_PRICE_PLAN_INVALID, "改价幅度超过20%，须先提交审批并携带 approvalId");
				}
				Boolean approved = remoteEmployeeService.checkApproved(String.valueOf(cmd.getApprovalId())).getData();
				if (!Boolean.TRUE.equals(approved)) {
					throw new BizException(ArtConstants.ERR_PRICE_PLAN_INVALID, "改价审批未通过，禁止生效");
				}
			}
		}
		plan.setStatus(cmd.getStatus() == null ? ArtConstants.PRICE_PLAN_ACTIVE : cmd.getStatus().byteValue());
		plan.setUpdateTime(Instant.now());
		pricePlanRepository.save(plan);
		if (beforePrice != null) {
			java.util.Map<String, Object> before = new java.util.LinkedHashMap<>();
			before.put("price", beforePrice);
			before.put("status", beforeStatus);
			java.util.Map<String, Object> after = new java.util.LinkedHashMap<>();
			after.put("price", plan.getPrice());
			after.put("status", plan.getStatus() == null ? null : plan.getStatus().intValue());
			artChangeLogService.recordDiff("PRICE", plan.getId(), plan.getSkuId(), before, after, "价格方案变更");
		}
		return plan.getId();
	}

	@Override
	public PricePlanVO getById(Long id) {
		return toVO(pricePlanRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "价格方案不存在")));
	}

	@Override
	public List<PricePlanVO> listBySku(Long skuId) {
		return pricePlanRepository.findBySkuId(skuId).stream().map(this::toVO).toList();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void disable(Long id) {
		TPricePlan plan = pricePlanRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "价格方案不存在"));
		plan.setStatus(ArtConstants.PRICE_PLAN_DISABLED);
		plan.setUpdateTime(Instant.now());
		pricePlanRepository.save(plan);
	}

	@Override
	public PriceCalcResultVO calcPrice(Long skuId, Long storeId, BigDecimal qty, Long memberId) {
		TSku sku = skuRepository.findById(skuId)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "SKU不存在：" + skuId));
		PriceCalcResultVO result = new PriceCalcResultVO();
		result.setSkuId(skuId);
		result.setOriginPrice(sku.getPrice());
		result.setUnitPrice(sku.getPrice());
		result.setDiscountType((byte) 0);
		result.setSellable(sku.getStatus() == ArtConstants.STATUS_ON_SALE);
		TProduct product = productRepository.findById(sku.getProductId()).orElse(null);
		if (result.getSellable() && (product == null || product.getStatus() != ArtConstants.STATUS_ON_SALE)) {
			result.setSellable(false);
		}
		if (!Boolean.TRUE.equals(result.getSellable())) {
			throw new BizException(ArtConstants.ERR_NOT_SELLABLE, "商品或 SKU 不在销售中，不可售卖");
		}
		Instant now = Instant.now();
		Long sid = storeId == null ? 0L : storeId;
		List<TPricePlan> candidates = pricePlanRepository
			.findBySkuIdAndStoreIdInAndEffectStartLessThanEqualAndEffectEndGreaterThanEqual(skuId,
					List.of(sid, 0L), now, now)
			.stream()
			.filter(p -> p.getStatus() == ArtConstants.PRICE_PLAN_ACTIVE)
			.filter(p -> p.getPriceType() != ArtConstants.PRICE_TYPE_MEMBER || memberId != null)
			.filter(p -> sid.equals(p.getStoreId()) || p.getStoreId() == 0L)
			.sorted(Comparator.comparing(TPricePlan::getPriority))
			.toList();
		// BR-05：无会员价/活动价/临期价方案时，按 CRM 会员等级折扣率实时折算（折扣率 < 1 才生效）
		if (!candidates.isEmpty()) {
			TPricePlan hit = candidates.get(0);
			result.setUnitPrice(hit.getPrice());
			result.setDiscountType(hit.getPriceType());
			result.setPricePlanId(hit.getId());
			result.setPromoId(hit.getPromoId());
		}
		else if (memberId != null && sku.getMemberPrice() != null) {
			result.setUnitPrice(sku.getMemberPrice());
			result.setDiscountType(ArtConstants.PRICE_TYPE_MEMBER);
		}
		else if (memberId != null && memberId > 0 && sku.getPrice() != null) {
			BigDecimal rate = memberDiscountRate(memberId);
			if (rate != null && rate.compareTo(BigDecimal.ZERO) > 0 && rate.compareTo(BigDecimal.ONE) < 0) {
				result.setUnitPrice(sku.getPrice().multiply(rate).setScale(2, RoundingMode.HALF_UP));
				result.setDiscountType(ArtConstants.PRICE_TYPE_MEMBER);
			}
		}
		return result;
	}

	/**
	 * 取会员等级折扣率；CRM 不可达或会员不存在时返回 null（按原价，不阻断计价）。
	 */
	private BigDecimal memberDiscountRate(Long memberId) {
		try {
			ApiResult<MemberSnapshotVO> snapshot = remoteCrmService.snapshot(memberId);
			if (snapshot == null || !ApiResult.SUCCESS_CODE.equals(snapshot.getCode()) || snapshot.getData() == null) {
				return null;
			}
			return snapshot.getData().getDiscountRate();
		}
		catch (RuntimeException e) {
			return null;
		}
	}

	private PricePlanVO toVO(TPricePlan plan) {
		PricePlanVO vo = new PricePlanVO();
		vo.setId(plan.getId());
		vo.setSkuId(plan.getSkuId());
		skuRepository.findById(plan.getSkuId()).ifPresent(s -> vo.setSkuName(s.getSkuCode()));
		vo.setStoreId(plan.getStoreId());
		vo.setBatchId(plan.getBatchId());
		vo.setPromoId(plan.getPromoId());
		vo.setPriceType(plan.getPriceType());
		vo.setPrice(plan.getPrice());
		vo.setDiscountRate(plan.getDiscountRate());
		vo.setEffectStart(plan.getEffectStart());
		vo.setEffectEnd(plan.getEffectEnd());
		vo.setStackable(plan.getStackable());
		vo.setPriority(plan.getPriority());
		vo.setApprovalId(plan.getApprovalId());
		vo.setOperatorEmpId(plan.getOperatorEmpId());
		vo.setStatus(plan.getStatus());
		vo.setCreateTime(plan.getCreateTime());
		return vo;
	}

}
