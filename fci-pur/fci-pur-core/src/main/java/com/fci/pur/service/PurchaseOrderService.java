package com.fci.pur.service;

import com.fci.common.api.PageResult;
import com.fci.pur.dto.cmd.PoCreateCmd;
import com.fci.pur.dto.vo.PurchaseOrderVO;

import java.util.List;

/**
 * 采购订单服务（REQ-SCM-003、BR-07 授权额度、BR-09 供应商资质）。
 *
 * @author fci
 */
public interface PurchaseOrderService {

	/**
	 * 创建采购订单（状态 0-草稿；供应商须合作中且资质未过期 PUR_001；
	 * 金额超授权额度须先审批 PUR_002，审批对接 employee 审批中心为 TODO 占位）。
	 * @return 采购单号 poNo
	 */
	String create(PoCreateCmd cmd);

	/**
	 * 下达采购订单（1-待审批 或 0-草稿 → 2-已下达）。
	 */
	void release(String poNo);

	/**
	 * 关闭采购订单（存在未完结验收单时拒绝，PUR_006）。
	 */
	void close(String poNo, String reason);

	/**
	 * 作废采购订单（仅草稿/待审批可作废）。
	 */
	void voidPo(String poNo, String reason);

	/**
	 * 按单号查询（含明细）。
	 */
	PurchaseOrderVO getByPoNo(String poNo);

	/**
	 * 分页查询采购订单。
	 */
	PageResult<PurchaseOrderVO> list(Byte status, Long storeId, Long supplierId, int page, int size);

	/**
	 * 按门店输出补货建议（REQ-SCM-001）：基于 fci-stk 提供的在库可用量、安全库存、近效期可售量、
	 * 近 7 日销量等真实因子计算建议补货量；建议量=安全库存+近销日均×覆盖天数−在库可用+近效期缺口。
	 * 天气/活动等外部系数暂无数据源，未纳入。
	 * @return 建议清单，元素为「skuId=..|建议补货=..kg|..」文本行（BI/前端聚合用）
	 */
	List<String> suggestReplenish(Long storeId);

}