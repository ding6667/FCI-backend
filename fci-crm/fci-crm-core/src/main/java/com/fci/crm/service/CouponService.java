package com.fci.crm.service;

import com.fci.common.api.PageResult;
import com.fci.crm.dto.CouponDtos.CouponIssueCmd;
import com.fci.crm.dto.CouponDtos.CouponQuery;
import com.fci.crm.dto.CouponDtos.CouponRollbackCmd;
import com.fci.crm.dto.CouponDtos.CouponTemplateCmd;
import com.fci.crm.dto.CouponDtos.CouponUseCmd;
import com.fci.crm.dto.CouponDtos.CouponVO;
import com.fci.crm.dto.CouponDtos.CouponVerifyByInstanceCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyVO;
import com.fci.crm.dto.CouponDtos.MemberCouponVO;

import java.math.BigDecimal;
import java.util.List;

/**
 * 优惠券服务（REQ-MKT-001～004，契约 MKT_001～009）。
 */
public interface CouponService {

	CouponVO createTemplate(CouponTemplateCmd cmd);

	CouponVO updateTemplate(Long couponId, CouponTemplateCmd cmd);

	CouponVO getTemplate(Long couponId);

	CouponVO stopTemplate(Long couponId);

	PageResult<CouponVO> pageTemplates(CouponQuery query);

	List<MemberCouponVO> issue(CouponIssueCmd cmd);

	PageResult<MemberCouponVO> pageMemberCoupons(Long memberId, Integer status, long current, long size);

	CouponVerifyVO verify(CouponVerifyCmd cmd);

	CouponVerifyVO verifyByInstance(CouponVerifyByInstanceCmd cmd);

	MemberCouponVO confirmUse(CouponUseCmd cmd);

	MemberCouponVO confirmUseByInstance(Long memberCouponId, Long orderId);

	MemberCouponVO rollback(CouponRollbackCmd cmd);

	List<MemberCouponVO> listUsable(Long memberId, Long storeId, BigDecimal orderAmount);

	/**
	 * 确认订单-优惠券可选列表（含不可用原因，不锁券）；口径与核销校验一致。
	 */
	List<com.fci.crm.dto.MallDtos.CouponOptionVO> options(Long memberId, BigDecimal orderAmount, boolean promoApplied,
			String channel);

	/**
	 * 券按实例解锁（1-使用中 → 0-未使用），用于下单失败补偿；非使用中状态忽略。
	 */
	void unlockByInstance(Long memberCouponId);

}
