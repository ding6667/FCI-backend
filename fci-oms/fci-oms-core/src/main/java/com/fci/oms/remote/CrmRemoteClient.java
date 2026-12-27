package com.fci.oms.remote;

import com.fci.crm.api.RemoteCrmService;
import com.fci.crm.dto.CouponDtos.CouponConfirmByInstanceCmd;
import com.fci.crm.dto.CouponDtos.CouponRollbackCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyByInstanceCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyVO;
import com.fci.crm.dto.CouponDtos.MemberCouponVO;
import com.fci.crm.dto.MallDtos.CouponOptionVO;
import com.fci.crm.dto.MallDtos.CouponUnlockCmd;
import com.fci.crm.dto.MallDtos.MemberAddressVO;
import com.fci.crm.dto.MallDtos.MemberBriefVO;
import com.fci.crm.dto.MemberDtos.MemberSnapshotVO;
import com.fci.crm.dto.MemberDtos.PointsChangeCmd;
import com.fci.crm.dto.MemberDtos.PointsRecordVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 会员域内部调用封装（下单验券、取消退券）。
 *
 * @author fci
 */
@Component
@RequiredArgsConstructor
public class CrmRemoteClient {

	private final RemoteCrmService remoteCrmService;

	public CouponVerifyVO verifyCoupon(CouponVerifyCmd cmd) {
		return RemoteCallSupport.unwrap(remoteCrmService.verifyCoupon(cmd), "券核销校验");
	}

	public CouponVerifyVO verifyCouponByInstance(CouponVerifyByInstanceCmd cmd) {
		return RemoteCallSupport.unwrap(remoteCrmService.verifyCouponByInstance(cmd), "券实例核销校验");
	}

	public void rollbackCoupon(CouponRollbackCmd cmd) {
		RemoteCallSupport.unwrap(remoteCrmService.rollbackCoupon(cmd), "退券");
	}

	/**
	 * 支付成功后按券实例确认核销（1→2 已使用）：订单仅持有 memberCouponId，无券码。
	 */
	public MemberCouponVO confirmCouponByInstance(Long memberCouponId, Long orderId) {
		CouponConfirmByInstanceCmd cmd = new CouponConfirmByInstanceCmd();
		cmd.setMemberCouponId(memberCouponId);
		cmd.setOrderId(orderId);
		return RemoteCallSupport.unwrap(remoteCrmService.confirmCouponByInstance(cmd), "券核销确认");
	}

	public MemberSnapshotVO snapshot(Long memberId) {
		return RemoteCallSupport.unwrap(remoteCrmService.snapshot(memberId), "会员快照");
	}

	/**
	 * 积分变动：正数赠送、负数退扣，幂等键 source + changeType + refNo（BR-31/BR-24 赔付赠送）。
	 */
	public PointsRecordVO addPoints(Long memberId, PointsChangeCmd cmd) {
		return RemoteCallSupport.unwrap(remoteCrmService.addPoints(memberId, cmd), "积分变动");
	}

	/**
	 * 会员简报（等级名称、折扣率、积分倍率）；不存在返回 null。
	 */
	public MemberBriefVO memberBrief(Long memberId) {
		return RemoteCallSupport.unwrap(remoteCrmService.memberBrief(memberId), "会员简报");
	}

	/**
	 * 会员收货地址（默认在前）。
	 */
	public java.util.List<MemberAddressVO> memberAddresses(Long memberId) {
		return RemoteCallSupport.unwrap(remoteCrmService.memberAddresses(memberId), "会员地址");
	}

	/**
	 * 优惠券可选列表（含不可用原因）。
	 */
	public java.util.List<CouponOptionVO> couponOptions(Long memberId, java.math.BigDecimal orderAmount, boolean promoApplied,
			Long storeId, String channel) {
		return RemoteCallSupport.unwrap(
				remoteCrmService.couponOptions(memberId, orderAmount, promoApplied, storeId, channel), "优惠券列表");
	}

	/**
	 * 券按实例解锁（1-使用中 → 0-未使用），多门店拆单失败补偿。
	 */
	public void unlockCouponByInstance(Long memberCouponId) {
		CouponUnlockCmd cmd = new CouponUnlockCmd();
		cmd.setMemberCouponId(memberCouponId);
		RemoteCallSupport.unwrap(remoteCrmService.unlockCouponByInstance(cmd), "优惠券解锁");
	}

}