package com.fci.art.service;

import com.fci.art.dto.ChangeLogDtos.ChangeLogQuery;
import com.fci.art.dto.ChangeLogDtos.ChangeLogVO;
import com.fci.common.api.PageResult;

import java.util.Map;

/**
 * 商品/价格关键字段变更追溯服务（PROD-008）。
 */
public interface ArtChangeLogService {

	/** 记录单字段变更。 */
	void record(String bizType, Long bizId, Long refSkuId, String fieldName, String beforeValue, String afterValue,
			String remark);

	/** 对比前后值，仅对发生变化的字段各记一条。 */
	void recordDiff(String bizType, Long bizId, Long refSkuId, Map<String, Object> before, Map<String, Object> after,
			String remark);

	/** 按业务类型/单据/SKU/操作人/时间分页查询。 */
	PageResult<ChangeLogVO> query(ChangeLogQuery query);

}