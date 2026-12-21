package com.fci.fin.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.fin.dto.BiDtos.AlertQuery;
import com.fci.fin.dto.BiDtos.AlertVO;
import com.fci.fin.dto.BiDtos.CostAllocationCmd;
import com.fci.fin.dto.BiDtos.CostAllocationQuery;
import com.fci.fin.dto.BiDtos.CostAllocationSummaryVO;
import com.fci.fin.dto.BiDtos.CostAllocationVO;
import com.fci.fin.dto.BiDtos.DailySalesRow;
import com.fci.fin.dto.BiDtos.DashboardVO;
import com.fci.fin.dto.BiDtos.ForecastPointVO;
import com.fci.fin.dto.BiDtos.ForecastQuery;
import com.fci.fin.dto.BiDtos.MetricQuery;
import com.fci.fin.dto.BiDtos.MetricVO;
import com.fci.fin.dto.BiDtos.SalesQuery;
import com.fci.fin.dto.BiDtos.WastageQuery;
import com.fci.fin.dto.BiDtos.WastageRow;
import com.fci.fin.service.BiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * BI 指标与经营报表接口（REQ-BI-001～007）。指标口径查询/下钻/ETL 刷新对齐契约路径 /reports/**。
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "经营分析-BI 报表")
public class BiController {

	private final BiService biService;

	@GetMapping("/bi/metrics")
	@PreAuthorize("hasAuthority('fin:bi:view')")
	@Operation(summary = "指标字典分页")
	public ApiResult<PageResult<MetricVO>> metrics(MetricQuery query) {
		return ApiResult.ok(biService.pageMetrics(query));
	}

	@GetMapping("/bi/metrics/active")
	@PreAuthorize("hasAuthority('fin:bi:view')")
	@Operation(summary = "启用指标清单")
	public ApiResult<List<MetricVO>> activeMetrics(
			@Parameter(description = "指标类别：SALES/STOCK/WASTE/STOCKOUT/MEMBER/PROFIT", example = "SALES")
			@RequestParam(required = false, defaultValue = "SALES") String metricType) {
		return ApiResult.ok(biService.listMetrics(metricType));
	}

	@GetMapping("/bi/sales")
	@PreAuthorize("hasAuthority('fin:bi:view')")
	@Operation(summary = "日销售汇总（按日聚合）")
	public ApiResult<List<DailySalesRow>> sales(SalesQuery query) {
		return ApiResult.ok(biService.salesSummary(query));
	}

	@GetMapping("/bi/wastage")
	@PreAuthorize("hasAuthority('fin:bi:view')")
	@Operation(summary = "批次损耗排行")
	public ApiResult<List<WastageRow>> wastage(WastageQuery query) {
		return ApiResult.ok(biService.wastage(query));
	}

	@GetMapping("/bi/dashboard")
	@PreAuthorize("hasAuthority('fin:bi:view')")
	@Operation(summary = "经营看板（销售额/毛利/损耗/临期/热销）")
	public ApiResult<DashboardVO> dashboard(
			@Parameter(description = "统计日期，空取最近有数据日", example = "2026-12-01")
			@RequestParam(required = false, defaultValue = "2026-12-01")
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate statDate,
			@Parameter(description = "门店ID，空为全部", example = "1")
			@RequestParam(required = false, defaultValue = "1") Long storeId) {
		return ApiResult.ok(biService.dashboard(statDate, storeId));
	}

	@GetMapping("/reports/metrics/{metricCode}")
	@PreAuthorize("hasAuthority('fin:bi:view')")
	@Operation(summary = "按指标编码查询指标值（宽表/实时聚合）")
	public ApiResult<Map<String, Object>> metric(
			@Parameter(description = "指标编码，如 BI001", example = "BI001") @PathVariable String metricCode,
			@Parameter(description = "开始营业日", example = "2026-12-01")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
			@Parameter(description = "结束营业日", example = "2026-12-01")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
			@Parameter(description = "门店ID，空为全部", example = "1") @RequestParam(required = false) Long storeId,
			@Parameter(description = "渠道，空为全部", example = "1") @RequestParam(required = false) Integer channel) {
		return ApiResult.ok(biService.queryMetric(metricCode,
				buildParams(dateFrom, dateTo, storeId, channel)));
	}

	@GetMapping("/reports/metrics/{metricCode}:drill")
	@PreAuthorize("hasAuthority('fin:bi:view')")
	@Operation(summary = "按维度下钻指标（门店/品类/渠道/时段等）")
	public ApiResult<List<Map<String, Object>>> drill(
			@Parameter(description = "指标编码，如 BI001", example = "BI001") @PathVariable String metricCode,
			@Parameter(description = "下钻维度：store/category/channel/time/sku/region/supplier/batch",
					example = "store") @RequestParam(required = false, defaultValue = "store") String dimension,
			@Parameter(description = "开始营业日", example = "2026-12-01")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
			@Parameter(description = "结束营业日", example = "2026-12-01")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
			@Parameter(description = "门店ID，空为全部", example = "1") @RequestParam(required = false) Long storeId,
			@Parameter(description = "渠道，空为全部", example = "1") @RequestParam(required = false) Integer channel) {
		return ApiResult.ok(biService.drillDown(metricCode, dimension,
				buildParams(dateFrom, dateTo, storeId, channel)));
	}

	@PostMapping("/reports/refresh-etl")
	@PreAuthorize("hasAuthority('fin:bi:view')")
	@Operation(summary = "重算指定营业日经营宽表（幂等）")
	public ApiResult<Integer> refreshEtl(
			@Parameter(description = "营业日，空取当日", example = "2026-12-01")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bizDate) {
		return ApiResult.ok(biService.refreshEtl(bizDate));
	}

	@PostMapping("/bi/cost-allocations")
	@PreAuthorize("hasAuthority('fin:bi:view')")
	@Operation(summary = "费用分摊计算并落库（REQ-BI-003，券让利/配送补贴/佣金按金额/数量/均摊）")
	public ApiResult<List<CostAllocationVO>> allocateCost(@Valid @RequestBody CostAllocationCmd cmd) {
		return ApiResult.ok(biService.allocateCost(cmd));
	}

	@GetMapping("/bi/cost-allocations")
	@PreAuthorize("hasAuthority('fin:bi:view')")
	@Operation(summary = "费用分摊明细分页查询")
	public ApiResult<PageResult<CostAllocationVO>> pageCostAllocations(CostAllocationQuery query) {
		return ApiResult.ok(biService.pageCostAllocations(query));
	}

	@GetMapping("/bi/cost-allocations/summary")
	@PreAuthorize("hasAuthority('fin:bi:view')")
	@Operation(summary = "费用分摊按费用类型汇总")
	public ApiResult<List<CostAllocationSummaryVO>> costAllocationSummary(CostAllocationQuery query) {
		return ApiResult.ok(biService.costAllocationSummary(query));
	}

	@GetMapping("/bi/forecast")
	@PreAuthorize("hasAuthority('fin:bi:view')")
	@Operation(summary = "销量趋势预测（REQ-BI-008，基于历史销量移动平均，品类×门店×日粒度）")
	public ApiResult<List<ForecastPointVO>> forecast(ForecastQuery query) {
		return ApiResult.ok(biService.forecast(query));
	}

	@GetMapping("/bi/alerts")
	@PreAuthorize("hasAuthority('fin:bi:view')")
	@Operation(summary = "库存与流失预警（REQ-BI-008，低库存可用天数/会员购买下滑）")
	public ApiResult<List<AlertVO>> alerts(AlertQuery query) {
		return ApiResult.ok(biService.alerts(query));
	}

	private Map<String, Object> buildParams(LocalDate dateFrom, LocalDate dateTo, Long storeId, Integer channel) {
		Map<String, Object> params = new HashMap<>();
		params.put("dateFrom", dateFrom);
		params.put("dateTo", dateTo);
		params.put("storeId", storeId);
		params.put("channel", channel);
		return params;
	}

}
