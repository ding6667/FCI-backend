package com.fci.art.service;

import com.fci.art.dto.PricePlanVO;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * 定价出口（REQ-PROD-005/006，BR-01/02/04/05/07/14）。
 *
 * <p>
 * 全系统唯一的金额舍入入口与成本保护线判定入口；临期折价写入价格方案并联动批次，
 * 生效价格清单供结算页/价格巡检复用。取价主链见 {@link PricePlanService#calcPrice}。
 * </p>
 *
 * @author fci
 */
public interface PricingService {

	/**
	 * 金额舍入（BR-01）：按分四舍五入，全系统单点实现，禁止其它位置再 setScale。
	 * @param raw 未舍入金额
	 * @param weighType 计量方式：1-散称按重 2-计件
	 * @return DECIMAL(10,2) 精度金额
	 */
	BigDecimal roundAmount(BigDecimal raw, Integer weighType);

	/**
	 * 成本保护线校验（BR-14）：拟用价格是否不低于当前生效成本。
	 * @return true 允许；false 需上级审批或只能报损
	 */
	boolean checkCostProtection(Long skuId, BigDecimal price);

	/**
	 * 临期阶梯折价（BR-05/07/14）：写 price_type=4 价格方案并尽量联动批次状态，
	 * 跨域不可写时降级为仅记录价格方案。
	 */
	void applyNearExpiryDiscount(Long batchId, BigDecimal rate, Long approvalId, String approvalNo);

	/**
	 * 生效价格清单（BR-04/06）：按门店+时点过滤，priority 升序返回。
	 */
	List<PricePlanVO> listEffectivePrice(Long skuId, Long storeId, Instant at);

}