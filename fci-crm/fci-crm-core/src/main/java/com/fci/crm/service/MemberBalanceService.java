package com.fci.crm.service;

import com.fci.common.api.PageResult;
import com.fci.crm.dto.BalanceDtos.BalancePayCmd;
import com.fci.crm.dto.BalanceDtos.BalanceRecordQuery;
import com.fci.crm.dto.BalanceDtos.BalanceRecordVO;
import com.fci.crm.dto.BalanceDtos.BalanceRefundCmd;
import com.fci.crm.dto.BalanceDtos.BalanceVO;
import com.fci.crm.dto.BalanceDtos.RechargeCmd;

/**
 * 会员储值余额服务（REQ-MEMBER-005）：充值、余额支付、退款回冲、账户与流水查询。
 */
public interface MemberBalanceService {

	/** 充值（含赠送）：ref_no 幂等，余额与累计充值增加。 */
	BalanceVO recharge(Long memberId, RechargeCmd cmd);

	/** 账户查询；未开户返回零余额视图。 */
	BalanceVO getBalance(Long memberId);

	/** 流水分页。 */
	PageResult<BalanceRecordVO> pageRecords(Long memberId, BalanceRecordQuery query);

	/** 余额支付扣款：余额不足拒绝，ref_no 幂等。 */
	BalanceVO pay(Long memberId, BalancePayCmd cmd);

	/** 退款回冲：余额增加，ref_no 幂等。 */
	BalanceVO refund(Long memberId, BalanceRefundCmd cmd);

}