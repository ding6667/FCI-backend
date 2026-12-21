package com.fci.stk.service;

import com.fci.stk.dto.cmd.ColdChainRecordSaveCmd;
import com.fci.stk.dto.vo.ColdChainRecordVO;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 冷链温湿度监控服务（INV-009）：采集记录与越限告警查询。
 */
public interface ColdChainService {

	/** 采集一条温湿度记录，按阈值实时判定越限。 */
	Long createRecord(ColdChainRecordSaveCmd cmd);

	/** 按门店/设备/批次/时间查询采集记录。 */
	List<ColdChainRecordVO> listRecords(Long storeId, String deviceNo, Long batchId, LocalDateTime start,
			LocalDateTime end);

	/** 查询越限告警记录。 */
	List<ColdChainRecordVO> listAlerts(Long storeId, LocalDateTime start, LocalDateTime end);

}