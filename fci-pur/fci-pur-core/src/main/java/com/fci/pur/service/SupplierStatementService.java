package com.fci.pur.service;

import com.fci.common.api.PageResult;
import com.fci.pur.dto.cmd.SupplierPaymentCmd;
import com.fci.pur.dto.cmd.SupplierStatementGenerateCmd;
import com.fci.pur.dto.vo.SupplierStatementVO;

/**
 * 供应商对账服务（SCM-008）：按实收与索赔生成应付、账期付款记录。
 *
 * @author fci
 */
public interface SupplierStatementService {

	/** 生成对账单：汇总期间实收（验收合格金额）减索赔，按供应商账期得应付与到期日（同周期幂等）。 */
	SupplierStatementVO generate(SupplierStatementGenerateCmd cmd, String idempotencyKey);

	/** 登记账期付款并回写已付金额与结清状态（按 idempotencyKey 幂等）。 */
	SupplierStatementVO pay(String statementNo, SupplierPaymentCmd cmd, String idempotencyKey);

	SupplierStatementVO getByNo(String statementNo);

	PageResult<SupplierStatementVO> list(Long supplierId, Byte status, int page, int size);

}