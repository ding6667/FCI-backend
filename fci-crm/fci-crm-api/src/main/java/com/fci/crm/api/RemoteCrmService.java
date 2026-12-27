package com.fci.crm.api;

import com.fci.common.api.ApiResult;
import com.fci.crm.dto.CouponDtos.CouponIssueCmd;
import com.fci.crm.dto.CouponDtos.CouponConfirmByInstanceCmd;
import com.fci.crm.dto.CouponDtos.CouponRollbackCmd;
import com.fci.crm.dto.CouponDtos.CouponUseCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyByInstanceCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyVO;
import com.fci.crm.dto.CouponDtos.MemberCouponVO;
import com.fci.crm.dto.MallDtos.CouponOptionVO;
import com.fci.crm.dto.MallDtos.CouponUnlockCmd;
import com.fci.crm.dto.MallDtos.MemberAddressVO;
import com.fci.crm.dto.MallDtos.MemberBriefVO;
import com.fci.crm.dto.MemberDtos.MemberRegisterCmd;
import com.fci.crm.dto.MemberDtos.MemberSnapshotVO;
import com.fci.crm.dto.MemberDtos.PointsChangeCmd;
import com.fci.crm.dto.MemberDtos.PointsRecordVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * CRM 对外契约（cloud 形态），订单/收银/营销等域按此声明客户端即可调用。
 *
 * <p>服务端实现在 {@code InnerCrmController}（类级 {@code /inner/crm}），本接口采用方法级完整路径
 * 与内部签名配置 {@link CrmFeignInnerConfig}，保证出站调用携带内部签名头。</p>
 *
 * @author 韩德沛 2400580417
 */
@FeignClient(contextId = "remoteCrmService", name = "fci-crm",
		url = "${fci.crm.base-url:http://localhost:9101}",
		configuration = CrmFeignInnerConfig.class)
public interface RemoteCrmService {

	/**
	 * 会员资产快照：等级折扣率、积分倍率、积分余额、信用分。
	 * @param memberId 会员ID，0 表示散客
	 */
	@GetMapping("/inner/crm/members/{id}/snapshot")
	ApiResult<MemberSnapshotVO> snapshot(@PathVariable("id") Long memberId);

	/**
	 * 按手机号取会员快照（收银台扫码识别会员）。
	 */
	@GetMapping("/inner/crm/members/by-phone/snapshot")
	ApiResult<MemberSnapshotVO> snapshotByPhone(@RequestParam("phone") String phone);

	/**
	 * 订单生效 / 退款时记账；幂等键为 source + changeType + refNo。
	 */
	@PostMapping("/inner/crm/members/{id}/points")
	ApiResult<PointsRecordVO> addPoints(@PathVariable("id") Long memberId, @RequestBody PointsChangeCmd cmd);

	/**
	 * 发券（营销批量发券）：按 couponId + memberIds 发放，返回首个持券实例。
	 */
	@PostMapping("/inner/crm/coupons/issue")
	ApiResult<MemberCouponVO> issueCoupon(@RequestBody CouponIssueCmd cmd);

	/**
	 * 券核销校验：0→1 锁定并返回抵扣额与应付金额。
	 */
	@PostMapping("/inner/crm/coupons/verify")
	ApiResult<CouponVerifyVO> verifyCoupon(@RequestBody CouponVerifyCmd cmd);

	/**
	 * 按券实例核销校验：无券码时以 memberCouponId 定位持券实例，0→1 锁定。
	 */
	@PostMapping("/inner/crm/coupons/verify-by-instance")
	ApiResult<CouponVerifyVO> verifyCouponByInstance(@RequestBody CouponVerifyByInstanceCmd cmd);

	/**
	 * 券核销确认：1→2 已使用，重复调用幂等。
	 */
	@PostMapping("/inner/crm/coupons/confirm")
	ApiResult<MemberCouponVO> confirmCoupon(@RequestBody CouponUseCmd cmd);

	/**
	 * 券核销确认（按券实例 memberCouponId）：支付成功后由订单域调用，1→2 已使用，重复调用幂等。
	 */
	@PostMapping("/inner/crm/coupons/confirm-by-instance")
	ApiResult<MemberCouponVO> confirmCouponByInstance(@RequestBody CouponConfirmByInstanceCmd cmd);

	/**
	 * 整单退款退券；部分退款返回 MKT_009。
	 */
	@PostMapping("/inner/crm/coupons/rollback")
	ApiResult<MemberCouponVO> rollbackCoupon(@RequestBody CouponRollbackCmd cmd);

	/**
	 * 顾客端会员注册（验证码已在 fci-auth 校验）：已存在返回 MBR_002。
	 */
	@PostMapping("/inner/crm/members/register")
	ApiResult<MemberBriefVO> registerMember(@RequestBody MemberRegisterCmd cmd);

	/**
	 * 按手机号取会员简报（顾客端登录）。
	 */
	@GetMapping("/inner/crm/members/by-phone")
	ApiResult<MemberBriefVO> memberByPhone(@RequestParam("phone") String phone);

	/**
	 * 按会员 ID 取会员简报（刷新令牌/令牌重建）。
	 */
	@GetMapping("/inner/crm/members/{id}/brief")
	ApiResult<MemberBriefVO> memberBrief(@PathVariable("id") Long memberId);

	/**
	 * 确认订单-优惠券可选列表（含不可用原因，不锁券）。
	 */
	@GetMapping("/inner/crm/coupons/options")
	ApiResult<java.util.List<CouponOptionVO>> couponOptions(@RequestParam("memberId") Long memberId,
			@RequestParam("orderAmount") java.math.BigDecimal orderAmount,
			@RequestParam(value = "promoApplied", required = false, defaultValue = "false") Boolean promoApplied,
			@RequestParam(value = "storeId", required = false) Long storeId,
			@RequestParam(value = "channel", required = false, defaultValue = "MINI") String channel);

	/**
	 * 券按实例解锁（1-使用中 → 0-未使用），用于多门店拆单提交失败补偿。
	 */
	@PostMapping("/inner/crm/coupons/unlock")
	ApiResult<Void> unlockCouponByInstance(@RequestBody CouponUnlockCmd cmd);

	/**
	 * 会员收货地址列表（订单域试算/提交取默认地址）。
	 */
	@GetMapping("/inner/crm/members/{id}/addresses")
	ApiResult<java.util.List<MemberAddressVO>> memberAddresses(@PathVariable("id") Long memberId);

	/**
	 * 会员资产摘要（积分/等级/成长值/可用券数，供 AI 问果只读查询）。
	 */
	@GetMapping("/inner/crm/members/{id}/wallet")
	ApiResult<com.fci.crm.dto.MallDtos.MemberWalletVO> memberWallet(@PathVariable("id") Long memberId);

	/**
	 * 会员券包列表（status 为空返回全部，供 AI 问果只读查询）。
	 */
	@GetMapping("/inner/crm/members/{id}/coupons")
	ApiResult<java.util.List<com.fci.crm.dto.MallDtos.MemberCouponBriefVO>> memberCoupons(
			@PathVariable("id") Long memberId,
			@RequestParam(value = "status", required = false) Integer status);

}
