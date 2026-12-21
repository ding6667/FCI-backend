package com.fci.oms.remote;

import com.fci.crm.api.RemoteCrmService;
import com.fci.crm.dto.CouponDtos.CouponConfirmByInstanceCmd;
import com.fci.crm.dto.CouponDtos.CouponRollbackCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyByInstanceCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyVO;
import com.fci.crm.dto.CouponDtos.MemberCouponVO;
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

}