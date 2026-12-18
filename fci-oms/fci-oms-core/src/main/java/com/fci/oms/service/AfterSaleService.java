package com.fci.oms.service;

import com.fci.oms.dto.AfterSaleCreateCmd;
import com.fci.oms.dto.AfterSaleHandleCmd;
import com.fci.oms.dto.AfterSaleTicketVO;
import com.fci.oms.dto.AssessCmd;
import com.fci.oms.dto.AssessResult;
import org.springframework.data.domain.Page;

import java.util.List;

/**
 * 售后工单（REQ-ORDER-008、UC-OMS-009/010、BR-17/23/24/25）。
 *
 * @author fci
 */
public interface AfterSaleService {

	/**
	 * 创建工单：BR-23 处理时限、BR-24 坏果占比核算、BR-25 快赔免凭证判据，订单→8-售后中。
	 */
	String create(AfterSaleCreateCmd cmd);

	AfterSaleTicketVO handle(String ticketNo, AfterSaleHandleCmd cmd);

	/**
	 * 核定责任与赔付标准额：按订单/商品占比或品类标准算标准应赔，校验时限与信用分快照，
	 * 判定快赔（BR-24/25/12），回写 approved_amount、责任批次并推进状态（待受理→处理中/已核定）。
	 */
	AssessResult assess(Long ticketId, AssessCmd cmd);

	/**
	 * 工单闭环：回填处理结果与责任归属（SUPPLIER/STORE/LOGISTICS/CUSTOMER/FORCE），
	 * 无其他未完结工单则订单 8-售后中 回到 6-已完成（BR-12/BR-17）。
	 */
	void closeTicket(Long ticketId, String result, String responsibility);

	AfterSaleTicketVO getByTicketNo(String ticketNo);

	Page<AfterSaleTicketVO> list(Long storeId, Byte status, Long memberId, int page, int size);

	/**
	 * 列出某批次产生的全部售后工单，支撑召回与索赔（BR-12 批次追溯）。
	 */
	List<AfterSaleTicketVO> listTicketsByBatch(String batchNo);

}
