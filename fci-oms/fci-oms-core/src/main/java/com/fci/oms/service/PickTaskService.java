package com.fci.oms.service;

import com.fci.oms.dto.PickSubmitCmd;
import com.fci.oms.dto.PickTaskVO;
import org.springframework.data.domain.Page;

import java.util.List;

/**
 * 拣货与复核任务（REQ-ORDER-006、UC-OMS-005、BR-11/19/29）。
 *
 * @author fci
 */
public interface PickTaskService {

	/**
	 * 领取任务开始拣货：0-待拣→1-拣货中，订单 2-待拣货→3-拣货中。
	 */
	void start(String taskNo, Long pickerEmpId);

	/**
	 * 提交拣货结果：逐行复秤净重按 BR-19 计算补差，超阈值（5%）转顾客确认；缺货按 BR-29 挂起。
	 */
	PickTaskVO submit(String taskNo, PickSubmitCmd cmd);

	/**
	 * 顾客确认补差后继续流转：2-待顾客确认→3-已复核。
	 */
	void confirmDiff(String taskNo);

	PickTaskVO getByTaskNo(String taskNo);

	List<PickTaskVO> listByOrder(Long orderId);

	Page<PickTaskVO> list(Long storeId, Byte status, int page, int size);

}
