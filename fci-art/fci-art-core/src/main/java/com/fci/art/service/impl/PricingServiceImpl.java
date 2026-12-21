package com.fci.art.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.art.constant.ArtConstants;
import com.fci.art.dto.PricePlanVO;
import com.fci.art.entity.TPricePlan;
import com.fci.art.entity.TSku;
import com.fci.art.repository.PricePlanRepository;
import com.fci.art.repository.SkuRepository;
import com.fci.art.security.OperatorContext;
import com.fci.art.service.PricingService;
import com.fci.common.api.ApiResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.employee.api.dto.ApprovalBrief;
import com.fci.employee.api.service.RemoteEmployeeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

/**
 * 定价出口实现（REQ-PROD-005/006，BR-01/02/04/05/07/14）。
 *
 * <p>
 * 舍入与成本保护为纯只读；临期折价写本域价格方案（price_type=4）。批次状态联动属 STK 域，
 * 当前无 {@code RemoteStkBatchService.getBatch(id)} 通道，按“跨域不可写则降级记录”处理：
 * 仅写价格方案并在审计字段留痕，批次 status→2-折价中 由 BatchService 负责。
 * </p>
 *
 * @author fci
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PricingServiceImpl implements PricingService {

	private static final BigDecimal MIN_RATE = BigDecimal.ZERO;

	private static final BigDecimal MAX_RATE = BigDecimal.ONE;

	private final PricePlanRepository pricePlanRepository;

	private final SkuRepository skuRepository;

	private final RemoteEmployeeService remoteEmployeeService;

	@Override
	public BigDecimal roundAmount(BigDecimal raw, Integer weighType) {
		if (raw == null) {
			throw new BizException(ErrorCode.COMMON_400, "待舍入金额不能为空");
		}
		// BR-01：散称按 0.01 元四舍五入，整单在行金额之上再舍入一次，均落到这里
		return raw.setScale(2, RoundingMode.HALF_UP);
	}

	@Override
	public boolean checkCostProtection(Long skuId, BigDecimal price) {
		if (skuId == null || price == null) {
			throw new BizException(ErrorCode.COMMON_400, "SKU ID 与价格不能为空");
		}
		TSku sku = skuRepository.findById(skuId)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "SKU不存在：" + skuId));
		BigDecimal cost = sku.getCostPrice();
		// 本域无 t_sku_cost 明细表，成本取 art_sku.cost_price 当前生效值（BR-14 成本口径单一）
		return cost == null || price.compareTo(cost) >= 0;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void applyNearExpiryDiscount(Long batchId, BigDecimal rate, Long approvalId, String approvalNo) {
		if (batchId == null) {
			throw new BizException(ErrorCode.COMMON_400, "批次ID不能为空");
		}
		validateRate(rate);
		// BR-07：改价需审批留痕。优先 approvalId（主键），否则按 approvalNo 解析审批记录并要求已通过
		Long resolvedApprovalId = resolveApprovalId(approvalId, approvalNo);
		List<TPricePlan> batchPlans = pricePlanRepository.findByBatchId(batchId);
		if (batchPlans.isEmpty()) {
			throw new BizException(ArtConstants.ERR_PRICE_PLAN_INVALID, "批次未关联价格方案，无法确定SKU/门店：" + batchId);
		}
		TPricePlan template = batchPlans.stream()
			.filter(p -> p.getPriceType() != ArtConstants.PRICE_TYPE_NEAR_EXPIRY)
			.findFirst()
			.orElse(batchPlans.get(0));
		TSku sku = skuRepository.findById(template.getSkuId())
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "SKU不存在：" + template.getSkuId()));
		BigDecimal discounted = roundAmount(sku.getPrice().multiply(rate).stripTrailingZeros(), null);
		if (!checkCostProtection(sku.getId(), discounted)) {
			throw new BizException(ArtConstants.ERR_PRICE_BELOW_COST, "折后价低于成本保护线，改走 recordWaste 报损（BR-14）");
		}
		Instant now = Instant.now();
		// 幂等：同一批次已有临期折价方案则更新而非追加，避免价格方案堆积
		TPricePlan plan = batchPlans.stream()
			.filter(p -> p.getPriceType() == ArtConstants.PRICE_TYPE_NEAR_EXPIRY)
			.findFirst()
			.orElseGet(() -> newPlan(template, batchId, now));
		plan.setPrice(discounted);
		plan.setDiscountRate(rate);
		plan.setEffectStart(now);
		plan.setEffectEnd(resolveEffectEnd(template, now));
		plan.setApprovalId(resolvedApprovalId);
		plan.setUpdateTime(now);
		pricePlanRepository.save(plan);
		// 跨域降级：STK 批次 status→2-折价中 由 BatchService 联动，本方法不写跨域数据
	}

	@Override
	public List<PricePlanVO> listEffectivePrice(Long skuId, Long storeId, Instant at) {
		if (skuId == null) {
			throw new BizException(ErrorCode.COMMON_400, "SKU ID不能为空");
		}
		Instant instant = at == null ? Instant.now() : at;
		Long sid = storeId == null ? 0L : storeId;
		return pricePlanRepository
			.findBySkuIdAndStoreIdInAndEffectStartLessThanEqualAndEffectEndGreaterThanEqual(skuId, List.of(sid, 0L),
					instant, instant)
			.stream()
			.filter(p -> p.getStatus() == ArtConstants.PRICE_PLAN_ACTIVE)
			.filter(p -> sid.equals(p.getStoreId()) || p.getStoreId() == 0L)
			.sorted(Comparator.comparing(TPricePlan::getPriority))
			.map(this::toVO)
			.toList();
	}

	private void validateRate(BigDecimal rate) {
		if (rate == null || rate.compareTo(MIN_RATE) <= 0 || rate.compareTo(MAX_RATE) >= 0) {
			throw new BizException(ErrorCode.COMMON_400, "折扣率必须大于0且小于1");
		}
	}

	/**
	 * 校验审批单是否通过。审批域不可达/调用异常时降级为“单号非空即放行”，仅显式 false 视为未通过。
	 */
	private boolean isApprovalPassed(Long approvalId) {
		try {
			ApiResult<Boolean> result = remoteEmployeeService.checkApproved(String.valueOf(approvalId));
			return !(result != null && Boolean.FALSE.equals(result.getData()));
		}
		catch (Exception e) {
			log.warn("员工域审批校验不可达，降级为非空判断放行，approvalId={}", approvalId, e);
			return true;
		}
	}

	/**
	 * 解析并校验临期改价审批：approvalId 优先（沿用原主键校验），否则按 approvalNo 查审批记录并要求已通过。
	 * 返回用于落库的价格方案 approvalId。
	 */
	private Long resolveApprovalId(Long approvalId, String approvalNo) {
		if (approvalId != null) {
			if (!isApprovalPassed(approvalId)) {
				throw new BizException(ErrorCode.APR_001.getCode(), "审批未通过，临期改价被拒绝（BR-07）：" + approvalId);
			}
			return approvalId;
		}
		if (StrUtil.isNotBlank(approvalNo)) {
			ApprovalBrief brief = fetchApprovalBrief(approvalNo);
			if (brief == null) {
				throw new BizException(ErrorCode.APR_001.getCode(), "审批单不存在或不可用：" + approvalNo);
			}
			if (!Integer.valueOf(1).equals(brief.approveResult())) {
				throw new BizException(ErrorCode.APR_001.getCode(), "审批未通过，临期改价被拒绝（BR-07）：" + approvalNo);
			}
			return brief.id();
		}
		throw new BizException(ErrorCode.APR_001.getCode(), "临期改价需审批单号（BR-07）");
	}

	private ApprovalBrief fetchApprovalBrief(String approvalNo) {
		try {
			ApiResult<ApprovalBrief> result = remoteEmployeeService.getApprovalByNo(approvalNo);
			if (result != null && ApiResult.SUCCESS_CODE.equals(result.getCode())) {
				return result.getData();
			}
			log.warn("查询审批记录未命中 approvalNo={} code={}", approvalNo, result == null ? "null" : result.getCode());
			return null;
		}
		catch (RuntimeException e) {
			log.warn("查询审批记录调用员工域失败 approvalNo={}", approvalNo, e);
			return null;
		}
	}

	private TPricePlan newPlan(TPricePlan template, Long batchId, Instant now) {
		TPricePlan plan = new TPricePlan();
		plan.setSkuId(template.getSkuId());
		plan.setStoreId(template.getStoreId() == null ? 0L : template.getStoreId());
		plan.setBatchId(batchId);
		plan.setPriceType(ArtConstants.PRICE_TYPE_NEAR_EXPIRY);
		plan.setStackable((byte) 0);
		plan.setPriority(template.getPriority() == null ? 1 : template.getPriority());
		plan.setStatus(ArtConstants.PRICE_PLAN_ACTIVE);
		Long operator = OperatorContext.currentEmpId();
		plan.setOperatorEmpId(operator == null ? 0L : operator);
		plan.setCreateTime(now);
		plan.setIsDeleted((byte) 0);
		return plan;
	}

	private Instant resolveEffectEnd(TPricePlan template, Instant now) {
		Instant end = template.getEffectEnd();
		// 批次 expire_date 属 STK 域不可读，降级为不早于模板结束、至少覆盖 7 天临期窗口
		if (end == null || !end.isAfter(now)) {
			return now.plus(7, ChronoUnit.DAYS);
		}
		return end;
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