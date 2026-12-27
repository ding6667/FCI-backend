package com.fci.crm.controller;

import com.fci.common.api.ApiResult;
import com.fci.crm.dto.CouponDtos.CouponIssueCmd;
import com.fci.crm.dto.CouponDtos.CouponConfirmByInstanceCmd;
import com.fci.crm.dto.CouponDtos.CouponRollbackCmd;
import com.fci.crm.dto.CouponDtos.CouponUseCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyByInstanceCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyVO;
import com.fci.crm.dto.CouponDtos.MemberCouponVO;
import com.fci.crm.dto.MarketingDtos.ReceiptReportCmd;
import com.fci.crm.dto.MallDtos.CouponOptionVO;
import com.fci.crm.dto.MallDtos.CouponUnlockCmd;
import com.fci.crm.dto.MallDtos.MemberBriefVO;
import com.fci.crm.dto.MallDtos.MemberCouponBriefVO;
import com.fci.crm.dto.MallDtos.MemberWalletVO;
import com.fci.crm.dto.MallMemberDtos.CouponWalletItemVO;
import com.fci.crm.dto.MallMemberDtos.MemberProfileVO;
import com.fci.crm.dto.MemberDtos.MemberRegisterCmd;
import com.fci.crm.dto.MemberDtos.MemberSnapshotVO;
import com.fci.crm.dto.MemberDtos.PointsChangeCmd;
import com.fci.crm.dto.MemberDtos.PointsRecordVO;
import com.fci.crm.service.CouponService;
import com.fci.crm.service.MallMemberService;
import com.fci.crm.service.MarketingService;
import com.fci.crm.service.MemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * CRM 内部接口，仅服务间调用；由 fci-security 的 InnerAuthFilter 校验签名与 nonce。
 *
 * <p>对外契约见 {@code com.fci.crm.api.RemoteCrmService}。</p>
 */
@RestController
@RequestMapping("/inner/crm")
@RequiredArgsConstructor
@Tag(name = "内部接口-CRM")
public class InnerCrmController {

	private final MemberService memberService;

	private final CouponService couponService;

	private final MarketingService marketingService;

	private final MallMemberService mallMemberService;

	@GetMapping("/members/{id}/snapshot")
	@Operation(summary = "会员资产快照（订单域核价）")
	public ApiResult<MemberSnapshotVO> snapshot(
			@Parameter(description = "会员ID，0 表示散客", example = "1") @PathVariable Long id) {
		return ApiResult.ok(memberService.snapshot(id));
	}

	@GetMapping("/members/by-phone/snapshot")
	@Operation(summary = "按手机号取会员快照")
	public ApiResult<MemberSnapshotVO> snapshotByPhone(
			@Parameter(description = "手机号", example = "13800000001") @RequestParam(required = false, defaultValue = "13800000001") String phone) {
		return ApiResult.ok(memberService.snapshot(memberService.getByPhone(phone).getId()));
	}

	@PostMapping("/members/{id}/points")
	@Operation(summary = "订单生效/退款时记账（幂等）")
	public ApiResult<PointsRecordVO> addPoints(
			@Parameter(description = "会员ID", example = "1") @PathVariable Long id,
			@Valid @RequestBody PointsChangeCmd cmd) {
		return ApiResult.ok(memberService.changePoints(id, cmd));
	}

	@PostMapping("/coupons/issue")
	@Operation(summary = "发券（营销批量发券）")
	public ApiResult<MemberCouponVO> issue(@Valid @RequestBody CouponIssueCmd cmd) {
		List<MemberCouponVO> issued = couponService.issue(cmd);
		return ApiResult.ok(issued.isEmpty() ? null : issued.get(0));
	}

	@PostMapping("/coupons/verify")
	@Operation(summary = "券核销校验")
	public ApiResult<CouponVerifyVO> verify(@Valid @RequestBody CouponVerifyCmd cmd) {
		return ApiResult.ok(couponService.verify(cmd));
	}

	@PostMapping("/coupons/verify-by-instance")
	@Operation(summary = "按券实例核销校验")
	public ApiResult<CouponVerifyVO> verifyByInstance(@Valid @RequestBody CouponVerifyByInstanceCmd cmd) {
		return ApiResult.ok(couponService.verifyByInstance(cmd));
	}

	@PostMapping("/coupons/confirm")
	@Operation(summary = "券核销确认")
	public ApiResult<MemberCouponVO> confirm(@Valid @RequestBody CouponUseCmd cmd) {
		return ApiResult.ok(couponService.confirmUse(cmd));
	}

	@PostMapping("/coupons/confirm-by-instance")
	@Operation(summary = "券核销确认（按券实例 memberCouponId，支付成功后由订单域调用）")
	public ApiResult<MemberCouponVO> confirmByInstance(@Valid @RequestBody CouponConfirmByInstanceCmd cmd) {
		return ApiResult.ok(couponService.confirmUseByInstance(cmd.getMemberCouponId(), cmd.getOrderId()));
	}

	@PostMapping("/coupons/rollback")
	@Operation(summary = "整单退款退券")
	public ApiResult<MemberCouponVO> rollback(@Valid @RequestBody CouponRollbackCmd cmd) {
		return ApiResult.ok(couponService.rollback(cmd));
	}

	@PostMapping("/members/register")
	@Operation(summary = "顾客端会员注册（验证码已由 fci-auth 校验）")
	public ApiResult<MemberBriefVO> register(@Valid @RequestBody MemberRegisterCmd cmd) {
		return ApiResult.ok(memberService.registerMall(cmd));
	}

	@GetMapping("/members/by-phone")
	@Operation(summary = "按手机号取会员简报（不存在返回 data=null）")
	public ApiResult<MemberBriefVO> memberByPhone(@RequestParam("phone") String phone) {
		return ApiResult.ok(memberService.briefByPhone(phone));
	}

	@GetMapping("/members/{id}/brief")
	@Operation(summary = "按会员 ID 取会员简报（不存在返回 data=null）")
	public ApiResult<MemberBriefVO> memberBrief(@PathVariable("id") Long id) {
		return ApiResult.ok(memberService.brief(id));
	}

	@GetMapping("/coupons/options")
	@Operation(summary = "确认订单-优惠券可选列表（含不可用原因，不锁券）")
	public ApiResult<List<CouponOptionVO>> couponOptions(@RequestParam("memberId") Long memberId,
			@RequestParam("orderAmount") java.math.BigDecimal orderAmount,
			@RequestParam(value = "promoApplied", required = false, defaultValue = "false") Boolean promoApplied,
			@RequestParam(value = "storeId", required = false) Long storeId,
			@RequestParam(value = "channel", required = false, defaultValue = "MINI") String channel) {
		return ApiResult.ok(couponService.options(memberId, orderAmount, Boolean.TRUE.equals(promoApplied), channel));
	}

	@PostMapping("/coupons/unlock")
	@Operation(summary = "券按实例解锁（1-使用中 → 0-未使用）")
	public ApiResult<Void> unlockCoupon(@RequestBody CouponUnlockCmd cmd) {
		couponService.unlockByInstance(cmd.getMemberCouponId());
		return ApiResult.ok();
	}

	@GetMapping("/members/{id}/addresses")
	@Operation(summary = "会员收货地址列表（订单域引用）")
	public ApiResult<List<com.fci.crm.dto.MallDtos.MemberAddressVO>> memberAddresses(@PathVariable("id") Long id) {
		return ApiResult.ok(mallMemberService.addressesApi(id));
	}

	@GetMapping("/members/{id}/wallet")
	@Operation(summary = "会员资产摘要（积分/等级/成长值/可用券数，供 AI 问果只读查询）")
	public ApiResult<MemberWalletVO> memberWallet(@PathVariable("id") Long id) {
		MemberProfileVO p = mallMemberService.profile(id);
		MemberWalletVO vo = new MemberWalletVO();
		vo.setMemberId(p.getMemberId());
		vo.setNickname(p.getNickname());
		vo.setLevelCode(p.getLevelCode());
		vo.setLevelName(p.getLevelName());
		vo.setDiscountRate(p.getDiscountRate());
		vo.setPointsRate(p.getPointsRate());
		vo.setPointsBalance(p.getPointsBalance());
		vo.setPointsTotal(p.getPointsTotal());
		vo.setGrowthValue(p.getGrowthValue());
		vo.setNextLevelName(p.getNextLevelName());
		vo.setGrowthToNext(p.getGrowthToNext());
		vo.setUsableCouponCount(p.getUsableCouponCount());
		return ApiResult.ok(vo);
	}

	@GetMapping("/members/{id}/coupons")
	@Operation(summary = "会员券包列表（供 AI 问果只读查询）")
	public ApiResult<List<MemberCouponBriefVO>> memberCoupons(@PathVariable("id") Long id,
			@RequestParam(value = "status", required = false) Integer status) {
		com.fci.common.api.PageResult<CouponWalletItemVO> page = mallMemberService.wallet(id, status, 1, 50);
		List<CouponWalletItemVO> rows = page == null || page.getRecords() == null ? List.of() : page.getRecords();
		List<MemberCouponBriefVO> out = new java.util.ArrayList<>();
		for (CouponWalletItemVO r : rows) {
			MemberCouponBriefVO vo = new MemberCouponBriefVO();
			vo.setMemberCouponId(r.getMemberCouponId());
			vo.setCouponName(r.getCouponName());
			vo.setCouponType(r.getCouponType());
			vo.setDiscountAmount(r.getDiscountAmount());
			vo.setDiscountRate(r.getDiscountRate());
			vo.setThresholdAmount(r.getThresholdAmount());
			vo.setScopeText(r.getScopeText());
			vo.setValidToText(r.getValidToText());
			vo.setStatus(r.getStatus());
			vo.setStatusText(r.getStatusText());
			vo.setRestrictionText(r.getRestrictionText());
			out.add(vo);
		}
		return ApiResult.ok(out);
	}

	@PostMapping("/outreach/receipt")
	@Operation(summary = "触达通道回执上报")
	public ApiResult<Void> reportReceipt(@Valid @RequestBody ReceiptReportCmd cmd) {
		marketingService.reportReceipt(cmd);
		return ApiResult.ok();
	}

}
