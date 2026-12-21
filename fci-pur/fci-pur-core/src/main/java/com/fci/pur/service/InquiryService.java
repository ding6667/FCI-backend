package com.fci.pur.service;

import com.fci.common.api.PageResult;
import com.fci.pur.dto.cmd.InquiryCreateCmd;
import com.fci.pur.dto.cmd.InquiryQuoteCmd;
import com.fci.pur.dto.vo.InquiryVO;

/**
 * 询价比价服务（SCM-002）：询价单 + 多供应商报价 + 加权评分择优。
 *
 * @author fci
 */
public interface InquiryService {

	/** 创建询价单（按 idempotencyKey 幂等）。 */
	InquiryVO create(InquiryCreateCmd cmd, String idempotencyKey);

	/** 登记供应商报价（同询价同供应商覆盖更新，按 idempotencyKey 幂等）。 */
	InquiryVO addQuote(String inquiryNo, InquiryQuoteCmd cmd, String idempotencyKey);

	/** 定标：对全部报价按价格/账期/时效加权评分，取最高分供应商，询价单转为已定标。 */
	InquiryVO award(String inquiryNo);

	InquiryVO getByNo(String inquiryNo);

	PageResult<InquiryVO> list(Byte status, int page, int size);

}