package com.fci.fin.service;

import com.fci.common.api.PageResult;
import com.fci.fin.dto.BiDtos.AlertQuery;
import com.fci.fin.dto.BiDtos.AlertVO;
import com.fci.fin.dto.BiDtos.BatchWasteUpsertCmd;
import com.fci.fin.dto.BiDtos.CostAllocationCmd;
import com.fci.fin.dto.BiDtos.CostAllocationQuery;
import com.fci.fin.dto.BiDtos.CostAllocationSummaryVO;
import com.fci.fin.dto.BiDtos.CostAllocationVO;
import com.fci.fin.dto.BiDtos.DailySalesRow;
import com.fci.fin.dto.BiDtos.DailySalesUpsertCmd;
import com.fci.fin.dto.BiDtos.DashboardVO;
import com.fci.fin.dto.BiDtos.ForecastPointVO;
import com.fci.fin.dto.BiDtos.ForecastQuery;
import com.fci.fin.dto.BiDtos.MetricQuery;
import com.fci.fin.dto.BiDtos.MetricVO;
import com.fci.fin.dto.BiDtos.SalesQuery;
import com.fci.fin.dto.BiDtos.WastageQuery;
import com.fci.fin.dto.BiDtos.WastageRow;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * BI 与报表服务（REQ-BI-001～007；宽表由 ETL 推送，本服务负责口径查询与看板聚合）。
 */
public interface BiService {

	PageResult<MetricVO> pageMetrics(MetricQuery query);

	List<MetricVO> listMetrics(String metricType);

	List<DailySalesRow> salesSummary(SalesQuery query);

	List<WastageRow> wastage(WastageQuery query);

	DashboardVO dashboard(LocalDate statDate, Long storeId);

	void upsertDailySales(DailySalesUpsertCmd cmd);

	void upsertBatchWaste(BatchWasteUpsertCmd cmd);

	/** 按指标编码从聚合宽表/实时聚合返回指标值（含口径版本、单位与维度条件）。 */
	Map<String, Object> queryMetric(String metricCode, Map<String, Object> params);

	/** 按门店/品类/时段等维度下钻，返回分组后的指标明细。 */
	List<Map<String, Object>> drillDown(String metricCode, String dimension, Map<String, Object> params);

	/** 重算指定营业日的经营宽表（幂等，重复执行结果一致）。 */
	int refreshEtl(LocalDate bizDate);

	/** 费用分摊（REQ-BI-003）：按金额/数量比例或均摊把费用总额分配到订单/门店/SKU，幂等落库。 */
	List<CostAllocationVO> allocateCost(CostAllocationCmd cmd);

	/** 费用分摊明细分页查询。 */
	PageResult<CostAllocationVO> pageCostAllocations(CostAllocationQuery query);

	/** 费用分摊按费用类型汇总。 */
	List<CostAllocationSummaryVO> costAllocationSummary(CostAllocationQuery query);

	/** 销量趋势预测（REQ-BI-008）：基于历史销量移动平均，输出品类×门店×日粒度。 */
	List<ForecastPointVO> forecast(ForecastQuery query);

	/** 库存与流失预警（REQ-BI-008）：低库存可用天数、会员购买人数下滑。 */
	List<AlertVO> alerts(AlertQuery query);

}
