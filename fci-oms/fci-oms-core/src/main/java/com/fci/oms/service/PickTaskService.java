package com.fci.oms.service;

import com.fci.oms.dto.PickSubmitCmd;
import com.fci.oms.dto.PickTaskVO;
import com.fci.oms.dto.ShortageReportCmd;
import com.fci.oms.dto.ShortageSubstituteCmd;
import com.fci.oms.dto.SubstituteVO;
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

	/**
	 * 缺货上报（REQ-ORDER-010）：登记缺货行，任务转 4-缺货挂起，等待顾客授权替换或退款。
	 */
	PickTaskVO reportShortage(String taskNo, ShortageReportCmd cmd);

	/**
	 * 缺货等价替换（BR-11）：按顾客授权逐行替换 SKU、重算差额，差额退款走 FIN 原路退/补收；
	 * 全部缺货行处理完毕后任务转已复核并推进订单，返回本次替换记录。
	 */
	List<SubstituteVO> substitute(String taskNo, ShortageSubstituteCmd cmd);

	/**
	 * 查询拣货任务的缺货替换记录。
	 */
	List<SubstituteVO> listSubstitutes(String taskNo);

}
