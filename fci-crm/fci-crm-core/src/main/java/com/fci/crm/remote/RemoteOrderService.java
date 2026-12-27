package com.fci.crm.remote;

import com.fci.common.api.ApiResult;
import com.fci.crm.remote.dto.MemberOrderStatDTO;
import com.fci.oms.api.OmsFeignInnerConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * CRM 依赖订单域（fci-oms），声明 CRM 所需的最小内部接口集。
 *
 * <p>用于会员注销前未完成订单校验与 RFM 标签计算；订单域上线后由 fci-oms 提供 /inner/order 实现。</p>
 *
 * @author 韩德沛 2400580417
 */
@FeignClient(contextId = "remoteOrderService", name = "fci-oms",
		url = "${fci.oms.base-url:http://localhost:9600}",
		path = "/inner/order", configuration = OmsFeignInnerConfig.class)
public interface RemoteOrderService {

	/**
	 * 统计会员未完成订单数（待支付/待出库/配送中），用于注销前校验。
	 */
	@GetMapping("/members/{memberId}/unfinished-count")
	ApiResult<Long> countUnfinishedOrders(@PathVariable("memberId") Long memberId);

	/**
	 * 会员近 90 天消费统计，用于 RFM 标签计算（R 最近消费天数 / F 频次 / M 金额）。
	 */
	@GetMapping("/members/{memberId}/stat")
	ApiResult<MemberOrderStatDTO> memberOrderStat(@PathVariable("memberId") Long memberId);

}
