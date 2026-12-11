package com.fci.oms.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.oms.constant.OmsConstants;
import com.fci.oms.dto.CompensationCreateCmd;
import com.fci.oms.dto.CompensationVO;
import com.fci.oms.entity.TAfterSaleTicket;
import com.fci.oms.entity.TCompensation;
import com.fci.oms.entity.TOrder;
import com.fci.oms.repository.AfterSaleTicketRepository;
import com.fci.oms.repository.CompensationRepository;
import com.fci.oms.repository.OrderRepository;
import com.fci.oms.security.OperatorContext;
import com.fci.oms.service.CompensationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 赔付与补偿发放实现（REQ-ORDER-010、BR-21 超时赔付、BR-24 坏果赔付、BR-25 快赔）。
 *
 * <p>
 * 现金发放走 FIN 支付域、发券/赠积分走 CRM 会员域、补发商品走 OMP/PUR 域，均 TODO 占位；
 * 标准应赔额核算、超标审批拦截（OMS_010）与发放状态机已闭环。
 * </p>
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class CompensationServiceImpl implements CompensationService {

	private final CompensationRepository compensationRepository;

	private final AfterSaleTicketRepository afterSaleTicketRepository;

	private final OrderRepository orderRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public String create(CompensationCreateCmd cmd) {
		TAfterSaleTicket ticket = afterSaleTicketRepository.findById(cmd.getTicketId())
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "售后工单不存在：" + cmd.getTicketId()));
		TOrder order = orderRepository.findById(ticket.getOrderId())
			.orElseThrow(() -> new BizException(OmsConstants.ERR_ORDER_NOT_FOUND, "订单不存在：" + ticket.getOrderId()));

		BigDecimal standard = standardAmount(cmd.getReasonCode(), ticket, order);
		BigDecimal amount = cmd.getCompAmount() == null ? BigDecimal.ZERO : cmd.getCompAmount();
		BigDecimal diff = amount.subtract(standard);
		if (diff.compareTo(BigDecimal.ZERO) > 0) {
			// TODO(employee 审批中心)：超标赔付须提交审批，通过后回写 approvalId 再放行
			throw new BizException(OmsConstants.ERR_COMP_NEED_APPROVAL,
					"赔付超出标准应赔额（标准=" + standard + "，申请=" + amount + "），须审批");
		}

		Instant now = Instant.now();
		TCompensation comp = new TCompensation();
		comp.setCompNo(nextCompNo());
		comp.setTicketId(cmd.getTicketId());
		comp.setOrderId(ticket.getOrderId());
		comp.setMemberId(ticket.getMemberId());
		comp.setCompType(cmd.getCompType().byteValue());
		comp.setCompAmount(amount);
		comp.setCouponId(cmd.getCouponId());
		comp.setPoints(cmd.getPoints() == null ? 0 : cmd.getPoints());
		comp.setReasonCode(cmd.getReasonCode());
		comp.setStandardAmount(standard);
		comp.setDiffFromStandard(diff.max(BigDecimal.ZERO));
		comp.setOperatorEmpId(OperatorContext.currentEmpId());
		comp.setOccurTime(now);
		comp.setStatus(OmsConstants.COMP_WAIT);
		comp.setCreateTime(now);
		comp.setUpdateTime(now);
		comp.setIsDeleted((byte) 0);
		compensationRepository.save(comp);
		return comp.getCompNo();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void issue(String compNo) {
		TCompensation comp = requireComp(compNo);
		if (comp.getStatus() != OmsConstants.COMP_WAIT) {
			throw new BizException(ErrorCode.COMMON_409, "仅待发放赔付单可发放：" + comp.getStatus());
		}
		// TODO(FIN 支付域)：comp_type=1 现金/原路退；TODO(CRM 会员域)：=2 发券、=4 赠积分；
		// TODO(OMP 运营域/PUR 采购域)：=3 补发商品
		comp.setStatus(OmsConstants.COMP_ISSUED);
		comp.setOccurTime(Instant.now());
		comp.setUpdateTime(Instant.now());
		compensationRepository.save(comp);
	}

	@Override
	public CompensationVO getByCompNo(String compNo) {
		return toVO(requireComp(compNo));
	}

	private BigDecimal standardAmount(String reasonCode, TAfterSaleTicket ticket, TOrder order) {
		if (StrUtil.isBlank(reasonCode)) {
			return BigDecimal.ZERO;
		}
		return switch (reasonCode) {
			// BR-21：超时赔付标准=运费全额退还
			case "TIMEOUT" -> order.getFreightAmount() == null ? BigDecimal.ZERO : order.getFreightAmount();
			// BR-24：坏果赔付标准=商品金额×问题占比
			case "BAD_FRUIT" -> order.getGoodsAmount()
				.multiply(ticket.getIssueRatio() == null ? BigDecimal.ZERO : ticket.getIssueRatio())
				.setScale(2, RoundingMode.HALF_UP);
			// 缺重退差：以工单核定金额为准
			case "SHORT_WEIGHT" -> ticket.getApprovedAmount() == null ? BigDecimal.ZERO : ticket.getApprovedAmount();
			// 破损赔付标准=工单核定金额
			case "DAMAGE" -> ticket.getApprovedAmount() == null ? BigDecimal.ZERO : ticket.getApprovedAmount();
			default -> BigDecimal.ZERO;
		};
	}

	private TCompensation requireComp(String compNo) {
		if (StrUtil.isBlank(compNo)) {
			throw new BizException(ErrorCode.COMMON_400, "赔付单号不能为空");
		}
		return compensationRepository.findByCompNo(compNo)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "赔付单不存在：" + compNo));
	}

	private String nextCompNo() {
		return "CP" + System.currentTimeMillis() + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
	}

	private CompensationVO toVO(TCompensation comp) {
		CompensationVO vo = new CompensationVO();
		vo.setId(comp.getId());
		vo.setCompNo(comp.getCompNo());
		vo.setTicketId(comp.getTicketId());
		vo.setOrderId(comp.getOrderId());
		vo.setMemberId(comp.getMemberId());
		vo.setCompType(comp.getCompType());
		vo.setCompAmount(comp.getCompAmount());
		vo.setCouponId(comp.getCouponId());
		vo.setMemberCouponId(comp.getMemberCouponId());
		vo.setPoints(comp.getPoints());
		vo.setReasonCode(comp.getReasonCode());
		vo.setStandardAmount(comp.getStandardAmount());
		vo.setDiffFromStandard(comp.getDiffFromStandard());
		vo.setApprovalId(comp.getApprovalId());
		vo.setOperatorEmpId(comp.getOperatorEmpId());
		vo.setOccurTime(comp.getOccurTime());
		vo.setStatus(comp.getStatus());
		return vo;
	}

}
