package com.fci.oms.service;

import com.fci.oms.dto.AfterSaleCreateCmd;
import com.fci.oms.dto.AfterSaleHandleCmd;
import com.fci.oms.dto.AfterSaleTicketVO;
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

	AfterSaleTicketVO getByTicketNo(String ticketNo);

	Page<AfterSaleTicketVO> list(Long storeId, Byte status, Long memberId, int page, int size);

	/**
	 * 列出某批次产生的全部售后工单，支撑召回与索赔（BR-12 批次追溯）。
	 */
	List<AfterSaleTicketVO> listTicketsByBatch(String batchNo);

}
