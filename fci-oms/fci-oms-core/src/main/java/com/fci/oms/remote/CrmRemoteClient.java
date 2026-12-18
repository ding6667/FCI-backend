package com.fci.oms.remote;

import com.fci.crm.api.RemoteCrmService;
import com.fci.crm.dto.CouponDtos.CouponRollbackCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyByInstanceCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyVO;
import com.fci.crm.dto.MemberDtos.MemberSnapshotVO;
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

	public MemberSnapshotVO snapshot(Long memberId) {
		return RemoteCallSupport.unwrap(remoteCrmService.snapshot(memberId), "会员快照");
	}

}