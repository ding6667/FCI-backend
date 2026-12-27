package com.fci.crm.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.crm.dto.MallDtos.CouponOptionVO;
import com.fci.crm.dto.MallMemberDtos.AddressSaveCmd;
import com.fci.crm.dto.MallMemberDtos.AddressVO;
import com.fci.crm.dto.MallMemberDtos.CouponWalletItemVO;
import com.fci.crm.dto.MallMemberDtos.MemberProfileVO;
import com.fci.crm.dto.MallMemberDtos.MyPointRecordVO;
import com.fci.crm.service.CouponService;
import com.fci.crm.service.MallMemberService;
import com.fci.security.web.CurrentMemberResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 顾客端会员中心接口（网关 /api/crm/m/**，会员令牌，MALL_MEMBER 权限）。
 *
 * <p>会员 ID 只从网关注入的 X-Member-Id 头解析，请求参数中的 memberId 一律忽略。</p>
 */
@RestController
@RequestMapping("/m")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('MALL_MEMBER')")
@Tag(name = "顾客端-会员中心")
public class CrmMallController {

	private final MallMemberService mallMemberService;

	private final CouponService couponService;

	private final CurrentMemberResolver currentMember;

	@GetMapping("/me")
	@Operation(summary = "C1 我的档案（等级/成长值/积分/券数）")
	public ApiResult<MemberProfileVO> me() {
		return ApiResult.ok(mallMemberService.profile(currentMember.requireId()));
	}

	@GetMapping("/me/coupons")
	@Operation(summary = "C2 我的券包")
	public ApiResult<PageResult<CouponWalletItemVO>> coupons(
			@RequestParam(required = false) Integer status,
			@RequestParam(required = false, defaultValue = "1") long current,
			@RequestParam(required = false, defaultValue = "50") long size) {
		return ApiResult.ok(mallMemberService.wallet(currentMember.requireId(), status, current, size));
	}

	@GetMapping("/me/points")
	@Operation(summary = "C3 我的积分流水")
	public ApiResult<PageResult<MyPointRecordVO>> points(
			@RequestParam(required = false, defaultValue = "1") long current,
			@RequestParam(required = false, defaultValue = "20") long size) {
		return ApiResult.ok(mallMemberService.points(currentMember.requireId(), current, size));
	}

	@GetMapping("/me/coupons:options")
	@Operation(summary = "C9 确认订单-优惠券可选列表（含不可用原因）")
	public ApiResult<List<CouponOptionVO>> couponOptions(
			@RequestParam BigDecimal orderAmount,
			@RequestParam(required = false, defaultValue = "false") boolean promoApplied,
			@RequestParam(required = false) Long storeId,
			@RequestParam(required = false, defaultValue = "MINI") String channel) {
		return ApiResult.ok(couponService.options(currentMember.requireId(), orderAmount, promoApplied, channel));
	}

	@GetMapping("/addresses")
	@Operation(summary = "C4 收货地址列表")
	public ApiResult<List<AddressVO>> addresses() {
		return ApiResult.ok(mallMemberService.listAddresses(currentMember.requireId()));
	}

	@PostMapping("/addresses")
	@Operation(summary = "C5 新增收货地址")
	public ApiResult<Map<String, Long>> createAddress(@RequestBody AddressSaveCmd cmd) {
		Long id = mallMemberService.createAddress(currentMember.requireId(), cmd);
		return ApiResult.ok(Map.of("id", id));
	}

	@PutMapping("/addresses/{id}")
	@Operation(summary = "C6 编辑收货地址")
	public ApiResult<AddressVO> updateAddress(@PathVariable long id, @RequestBody AddressSaveCmd cmd) {
		return ApiResult.ok(mallMemberService.updateAddress(currentMember.requireId(), id, cmd));
	}

	@DeleteMapping("/addresses/{id}")
	@Operation(summary = "C7 删除收货地址")
	public ApiResult<Void> deleteAddress(@PathVariable long id) {
		mallMemberService.deleteAddress(currentMember.requireId(), id);
		return ApiResult.ok();
	}

	@PutMapping("/addresses/{id}:default")
	@Operation(summary = "C8 设为默认地址")
	public ApiResult<Void> setDefaultAddress(@PathVariable long id) {
		mallMemberService.setDefaultAddress(currentMember.requireId(), id);
		return ApiResult.ok();
	}

}