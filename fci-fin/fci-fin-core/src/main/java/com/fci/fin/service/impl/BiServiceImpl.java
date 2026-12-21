package com.fci.fin.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.fin.dto.BiDtos.AllocLine;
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
import com.fci.fin.dto.BiDtos.TopSku;
import com.fci.fin.dto.BiDtos.WastageQuery;
import com.fci.fin.dto.BiDtos.WastageRow;
import com.fci.fin.entity.BiMetric;
import com.fci.fin.entity.CostAllocation;
import com.fci.fin.entity.RptBatchWaste;
import com.fci.fin.entity.RptDailySales;
import com.fci.fin.mapper.BiMetricMapper;
import com.fci.fin.mapper.CostAllocationMapper;
import com.fci.fin.mapper.RptBatchWasteMapper;
import com.fci.fin.mapper.RptDailySalesMapper;
import com.fci.fin.security.OperatorContext;
import com.fci.fin.service.BiService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * BI 实现：宽表由 ETL 推送（订单/库存域 TODO），本服务只做口径查询与看板聚合。
 */
@Service
@RequiredArgsConstructor
public class BiServiceImpl implements BiService {

	private static final Integer METRIC_VERSION = 1;

	/** 指标不存在（契约沿用 ART_003 参数校验语义）。 */
	private static final String METRIC_NOT_FOUND = "ART_003";

	/** BI 参数校验错误码（费用分摊入参）。 */
	private static final String BI_PARAM_INVALID = "FIN_BI_001";

	private final BiMetricMapper biMetricMapper;

	private final RptDailySalesMapper dailySalesMapper;

	private final RptBatchWasteMapper batchWasteMapper;

	private final CostAllocationMapper costAllocationMapper;

	@Override
	public PageResult<MetricVO> pageMetrics(MetricQuery query) {
		Page<BiMetric> page = biMetricMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()),
				Wrappers.<BiMetric>lambdaQuery()
					.eq(StringUtils.hasText(query.getMetricCode()), BiMetric::getMetricCode, query.getMetricCode())
					.eq(StringUtils.hasText(query.getMetricType()), BiMetric::getMetricType, query.getMetricType())
					.eq(query.getStatus() != null, BiMetric::getStatus, query.getStatus())
					.orderByAsc(BiMetric::getMetricCode));
		return PageResult.of(page.getRecords().stream().map(this::toVO).toList(),
				page.getTotal(), page.getCurrent(), page.getSize());
	}

	@Override
	public List<MetricVO> listMetrics(String metricType) {
		return biMetricMapper.selectList(Wrappers.<BiMetric>lambdaQuery()
				.eq(StringUtils.hasText(metricType), BiMetric::getMetricType, metricType)
				.eq(BiMetric::getStatus, 1)
				.orderByAsc(BiMetric::getMetricCode))
			.stream()
			.map(this::toVO)
			.toList();
	}

	@Override
	public List<DailySalesRow> salesSummary(SalesQuery query) {
		Map<LocalDate, List<RptDailySales>> grouped = loadDailyRows(query.getDateFrom(), query.getDateTo(),
				query.getStoreId(), query.getChannel())
			.stream()
			.collect(Collectors.groupingBy(RptDailySales::getStatDate, LinkedHashMap::new, Collectors.toList()));
		return grouped.entrySet().stream().map(entry -> {
			DailySalesRow row = new DailySalesRow();
			row.setStatDate(entry.getKey());
			row.setSaleAmount(sum(entry.getValue(), RptDailySales::getSaleAmount));
			row.setCostAmount(sum(entry.getValue(), RptDailySales::getCostAmount));
			row.setGrossProfit(sum(entry.getValue(), RptDailySales::getGrossProfit));
			row.setWasteAmount(sum(entry.getValue(), RptDailySales::getWasteAmount));
			row.setOrderCount(entry.getValue().stream()
				.map(RptDailySales::getOrderCount)
				.filter(v -> v != null)
				.mapToLong(Integer::longValue)
				.sum());
			row.setMemberCount(entry.getValue().stream()
				.map(RptDailySales::getMemberCount)
				.filter(v -> v != null)
				.mapToLong(Integer::longValue)
				.sum());
			row.setNewMemberCount(entry.getValue().stream()
				.map(RptDailySales::getNewMemberCount)
				.filter(v -> v != null)
				.mapToLong(Integer::longValue)
				.sum());
			row.setGrossMargin(ratio(row.getGrossProfit(), row.getSaleAmount()));
			return row;
		}).sorted(Comparator.comparing(DailySalesRow::getStatDate)).toList();
	}

	@Override
	public List<WastageRow> wastage(WastageQuery query) {
		return batchWasteMapper.selectList(Wrappers.<RptBatchWaste>lambdaQuery()
				.ge(query.getDateFrom() != null, RptBatchWaste::getStatDate, query.getDateFrom())
				.le(query.getDateTo() != null, RptBatchWaste::getStatDate, query.getDateTo())
				.eq(query.getStoreId() != null, RptBatchWaste::getStoreId, query.getStoreId())
				.eq(query.getSkuId() != null, RptBatchWaste::getSkuId, query.getSkuId())
				.orderByDesc(RptBatchWaste::getWasteAmount)
				.last("LIMIT 500"))
			.stream()
			.map(this::toWastageRow)
			.toList();
	}

	@Override
	public DashboardVO dashboard(LocalDate statDate, Long storeId) {
		LocalDate date = statDate == null ? latestStatDate() : statDate;
		DashboardVO vo = new DashboardVO();
		vo.setStatDate(date);
		vo.setStoreId(storeId);
		if (date == null) {
			vo.setSaleAmount(BigDecimal.ZERO);
			vo.setGrossProfit(BigDecimal.ZERO);
			vo.setGrossMargin(BigDecimal.ZERO);
			vo.setWasteAmount(BigDecimal.ZERO);
			vo.setTopSkus(List.of());
			return vo;
		}
		List<RptDailySales> rows = loadDailyRows(date, date, storeId, null);
		BigDecimal sale = sum(rows, RptDailySales::getSaleAmount);
		BigDecimal profit = sum(rows, RptDailySales::getGrossProfit);
		long orders = rows.stream().map(RptDailySales::getOrderCount).filter(v -> v != null)
			.mapToLong(Integer::longValue).sum();
		long members = rows.stream().map(RptDailySales::getMemberCount).filter(v -> v != null)
			.mapToLong(Integer::longValue).sum();
		vo.setSaleAmount(sale);
		vo.setGrossProfit(profit);
		vo.setGrossMargin(ratio(profit, sale));
		vo.setOrderCount(orders);
		vo.setMemberOrderRatio(orders == 0 ? BigDecimal.ZERO
				: BigDecimal.valueOf(members)
					.multiply(BigDecimal.valueOf(100))
					.divide(BigDecimal.valueOf(orders), 2, RoundingMode.HALF_UP));
		vo.setWasteAmount(sum(rows, RptDailySales::getWasteAmount));
		Long nearExpiry = batchWasteMapper.selectCount(Wrappers.<RptBatchWaste>lambdaQuery()
			.eq(RptBatchWaste::getStatDate, date)
			.eq(storeId != null, RptBatchWaste::getStoreId, storeId)
			.le(RptBatchWaste::getRemainingDays, 3)
			.ge(RptBatchWaste::getRemainingDays, 0));
		vo.setNearExpiryBatchCount(nearExpiry == null ? 0 : nearExpiry);
		vo.setTopSkus(rows.stream()
			.collect(Collectors.groupingBy(RptDailySales::getSkuId,
					Collectors.reducing(BigDecimal.ZERO, r -> nvl(r.getSaleAmount()), BigDecimal::add)))
			.entrySet()
			.stream()
			.sorted(Map.Entry.<Long, BigDecimal>comparingByValue().reversed())
			.limit(5)
			.map(entry -> {
				TopSku top = new TopSku();
				top.setSkuId(entry.getKey());
				top.setSaleAmount(entry.getValue());
				return top;
			})
			.toList());
		return vo;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void upsertDailySales(DailySalesUpsertCmd cmd) {
		RptDailySales existing = dailySalesMapper.selectOne(Wrappers.<RptDailySales>lambdaQuery()
			.eq(RptDailySales::getStatDate, cmd.getStatDate())
			.eq(RptDailySales::getStoreId, cmd.getStoreId())
			.eq(RptDailySales::getSkuId, cmd.getSkuId())
			.eq(RptDailySales::getChannel, cmd.getChannel())
			.last("LIMIT 1"));
		RptDailySales row = existing == null ? new RptDailySales() : existing;
		row.setStatDate(cmd.getStatDate());
		row.setStoreId(cmd.getStoreId());
		row.setRegion(cmd.getRegion());
		row.setChannel(cmd.getChannel());
		row.setSkuId(cmd.getSkuId());
		row.setCategoryId(cmd.getCategoryId());
		row.setBrandId(cmd.getBrandId());
		row.setSaleQty(cmd.getSaleQty());
		row.setNetWeight(cmd.getNetWeight());
		row.setSaleAmount(cmd.getSaleAmount());
		row.setDiscountAmount(cmd.getDiscountAmount());
		row.setCostAmount(cmd.getCostAmount());
		row.setGrossProfit(cmd.getGrossProfit());
		row.setOrderCount(cmd.getOrderCount());
		row.setMemberCount(cmd.getMemberCount());
		row.setNewMemberCount(cmd.getNewMemberCount());
		row.setWasteAmount(cmd.getWasteAmount());
		row.setEtlTime(LocalDateTime.now());
		row.setMetricVersion(METRIC_VERSION);
		if (existing == null) {
			dailySalesMapper.insert(row);
		}
		else {
			dailySalesMapper.updateById(row);
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void upsertBatchWaste(BatchWasteUpsertCmd cmd) {
		RptBatchWaste existing = batchWasteMapper.selectOne(Wrappers.<RptBatchWaste>lambdaQuery()
			.eq(RptBatchWaste::getStatDate, cmd.getStatDate())
			.eq(RptBatchWaste::getBatchId, cmd.getBatchId())
			.last("LIMIT 1"));
		RptBatchWaste row = existing == null ? new RptBatchWaste() : existing;
		row.setStatDate(cmd.getStatDate());
		row.setStoreId(cmd.getStoreId());
		row.setBatchId(cmd.getBatchId());
		row.setSkuId(cmd.getSkuId());
		row.setSupplierId(cmd.getSupplierId());
		row.setInQty(cmd.getInQty());
		row.setSoldQty(cmd.getSoldQty());
		row.setWasteQty(cmd.getWasteQty());
		row.setStockQty(cmd.getStockQty());
		row.setWasteAmount(cmd.getWasteAmount());
		row.setLossRatio(ratio(cmd.getWasteQty(), cmd.getInQty()));
		row.setStockAgeDays(cmd.getStockAgeDays());
		row.setTurnoverDays(cmd.getTurnoverDays());
		row.setRemainingDays(cmd.getRemainingDays());
		row.setExpireQty(cmd.getExpireQty());
		row.setEtlTime(LocalDateTime.now());
		row.setMetricVersion(METRIC_VERSION);
		if (existing == null) {
			batchWasteMapper.insert(row);
		}
		else {
			batchWasteMapper.updateById(row);
		}
	}

	@Override
	public Map<String, Object> queryMetric(String metricCode, Map<String, Object> params) {
		BiMetric metric = requireMetric(metricCode);
		LocalDate from = toLocalDate(params == null ? null : params.get("dateFrom"));
		LocalDate to = toLocalDate(params == null ? null : params.get("dateTo"));
		Long storeId = toLong(params == null ? null : params.get("storeId"));
		Integer channel = toInteger(params == null ? null : params.get("channel"));
		Map<String, Object> result = new LinkedHashMap<>();
		result.put("metricCode", metric.getMetricCode());
		result.put("metricName", metric.getMetricName());
		result.put("metricType", metric.getMetricType());
		result.put("unit", metric.getUnit());
		result.put("value", computeMetricValue(metric, from, to, storeId, channel));
		result.put("metricVersion", metric.getVersion());
		result.put("dateFrom", from);
		result.put("dateTo", to);
		result.put("storeId", storeId);
		result.put("channel", channel);
		return result;
	}

	@Override
	public List<Map<String, Object>> drillDown(String metricCode, String dimension, Map<String, Object> params) {
		BiMetric metric = requireMetric(metricCode);
		LocalDate from = toLocalDate(params == null ? null : params.get("dateFrom"));
		LocalDate to = toLocalDate(params == null ? null : params.get("dateTo"));
		Long storeId = toLong(params == null ? null : params.get("storeId"));
		Integer channel = toInteger(params == null ? null : params.get("channel"));
		boolean wasteTable = useWasteTable(metric);
		String groupColumn = resolveDimensionColumn(dimension, wasteTable);
		String valueExpr = wasteTable ? wasteValueExpr(metric) : dailyValueExpr(metric);
		if (wasteTable) {
			return batchWasteMapper.selectMaps(Wrappers.<RptBatchWaste>query()
				.select(groupColumn + " AS dimKey", valueExpr + " AS value")
				.ge(from != null, "stat_date", from)
				.le(to != null, "stat_date", to)
				.eq(storeId != null, "store_id", storeId)
				.groupBy(groupColumn)
				.orderByDesc("value")
				.last("LIMIT 200"));
		}
		return dailySalesMapper.selectMaps(Wrappers.<RptDailySales>query()
			.select(groupColumn + " AS dimKey", valueExpr + " AS value")
			.ge(from != null, "stat_date", from)
			.le(to != null, "stat_date", to)
			.eq(storeId != null, "store_id", storeId)
			.eq(channel != null, "channel", channel)
			.groupBy(groupColumn)
			.orderByDesc("value")
			.last("LIMIT 200"));
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public int refreshEtl(LocalDate bizDate) {
		LocalDate date = bizDate == null ? LocalDate.now() : bizDate;
		LocalDateTime now = LocalDateTime.now();
		int affected = 0;
		List<RptDailySales> sales = dailySalesMapper.selectList(Wrappers.<RptDailySales>lambdaQuery()
			.eq(RptDailySales::getStatDate, date));
		for (RptDailySales row : sales) {
			row.setGrossProfit(nvl(row.getSaleAmount()).subtract(nvl(row.getCostAmount())));
			row.setEtlTime(now);
			row.setMetricVersion(METRIC_VERSION);
			dailySalesMapper.updateById(row);
			affected++;
		}
		List<RptBatchWaste> wastes = batchWasteMapper.selectList(Wrappers.<RptBatchWaste>lambdaQuery()
			.eq(RptBatchWaste::getStatDate, date));
		for (RptBatchWaste row : wastes) {
			row.setLossRatio(safeRatio(row.getWasteQty(), row.getInQty()));
			row.setEtlTime(now);
			row.setMetricVersion(METRIC_VERSION);
			batchWasteMapper.updateById(row);
			affected++;
		}
		return affected;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public List<CostAllocationVO> allocateCost(CostAllocationCmd cmd) {
		if (cmd.getLines() == null || cmd.getLines().isEmpty()) {
			throw new BizException(BI_PARAM_INVALID, "分摊目标不能为空");
		}
		BigDecimal total = nvl(cmd.getTotalAmount());
		String basis = cmd.getAllocBasis() == null ? "AMOUNT" : cmd.getAllocBasis().trim().toUpperCase();
		String sourceRef = StringUtils.hasText(cmd.getSourceRef()) ? cmd.getSourceRef().trim() : null;
		// 幂等：同一来源单号+费用类型已分摊则直接返回既有明细，不重复入账
		if (sourceRef != null) {
			List<CostAllocation> existed = costAllocationMapper.selectList(Wrappers.<CostAllocation>lambdaQuery()
				.eq(CostAllocation::getSourceRef, sourceRef)
				.eq(CostAllocation::getExpenseType, cmd.getExpenseType())
				.orderByAsc(CostAllocation::getId));
			if (!existed.isEmpty()) {
				return existed.stream().map(this::toCostAllocationVO).toList();
			}
		}
		List<BigDecimal> bases = new ArrayList<>();
		BigDecimal baseTotal = BigDecimal.ZERO;
		for (AllocLine line : cmd.getLines()) {
			BigDecimal base;
			if ("EVEN".equals(basis)) {
				base = BigDecimal.ONE;
			}
			else if ("QTY".equals(basis)) {
				base = line.getQty() != null ? line.getQty() : nvl(line.getBaseAmount());
			}
			else {
				base = nvl(line.getBaseAmount());
			}
			bases.add(base);
			baseTotal = baseTotal.add(base);
		}
		// 按比例逐行取分，末行承接残差，保证各行之和严格等于分摊总额（BR-01 舍入）
		List<BigDecimal> amounts = new ArrayList<>();
		BigDecimal allocated = BigDecimal.ZERO;
		for (int i = 0; i < bases.size(); i++) {
			BigDecimal amount;
			if (i == bases.size() - 1) {
				amount = total.subtract(allocated).setScale(2, RoundingMode.HALF_UP);
			}
			else if (baseTotal.signum() == 0) {
				amount = total.divide(BigDecimal.valueOf(bases.size()), 2, RoundingMode.HALF_UP);
			}
			else {
				amount = total.multiply(bases.get(i)).divide(baseTotal, 2, RoundingMode.HALF_UP);
			}
			amounts.add(amount);
			allocated = allocated.add(amount);
		}
		LocalDateTime now = LocalDateTime.now();
		Long empId = OperatorContext.currentEmpId();
		List<CostAllocationVO> result = new ArrayList<>();
		for (int i = 0; i < cmd.getLines().size(); i++) {
			AllocLine line = cmd.getLines().get(i);
			CostAllocation row = new CostAllocation();
			row.setAllocNo(nextAllocNo());
			row.setBizDate(cmd.getBizDate());
			row.setExpenseType(cmd.getExpenseType());
			row.setSourceRef(sourceRef);
			row.setOrderId(cmd.getOrderId());
			row.setOrderNo(cmd.getOrderNo());
			row.setStoreId(cmd.getStoreId() == null ? 0L : cmd.getStoreId());
			row.setSkuId(line.getSkuId());
			row.setAllocBasis(basis);
			row.setBaseAmount(bases.get(i));
			row.setTotalAmount(total);
			row.setAllocAmount(amounts.get(i));
			if (baseTotal.signum() > 0 && !"EVEN".equals(basis)) {
				row.setAllocRatio(bases.get(i).divide(baseTotal, 6, RoundingMode.HALF_UP));
			}
			else {
				row.setAllocRatio(BigDecimal.ONE.divide(BigDecimal.valueOf(bases.size()), 6, RoundingMode.HALF_UP));
			}
			row.setIdempotentKey(buildAllocKey(sourceRef, cmd.getExpenseType(), cmd.getStoreId(), line.getSkuId(), i));
			row.setMetricVersion(METRIC_VERSION);
			row.setOperatorEmpId(empId);
			row.setRemark(cmd.getRemark());
			costAllocationMapper.insert(row);
			result.add(toCostAllocationVO(row));
		}
		return result;
	}

	@Override
	public PageResult<CostAllocationVO> pageCostAllocations(CostAllocationQuery query) {
		Page<CostAllocation> page = costAllocationMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()),
				Wrappers.<CostAllocation>lambdaQuery()
					.eq(query.getExpenseType() != null, CostAllocation::getExpenseType, query.getExpenseType())
					.eq(query.getStoreId() != null, CostAllocation::getStoreId, query.getStoreId())
					.eq(query.getSkuId() != null, CostAllocation::getSkuId, query.getSkuId())
					.eq(StringUtils.hasText(query.getOrderNo()), CostAllocation::getOrderNo, query.getOrderNo())
					.ge(query.getDateFrom() != null, CostAllocation::getBizDate, query.getDateFrom())
					.le(query.getDateTo() != null, CostAllocation::getBizDate, query.getDateTo())
					.orderByDesc(CostAllocation::getBizDate)
					.orderByDesc(CostAllocation::getId));
		return PageResult.of(page.getRecords().stream().map(this::toCostAllocationVO).toList(), page.getTotal(),
				page.getCurrent(), page.getSize());
	}

	@Override
	public List<CostAllocationSummaryVO> costAllocationSummary(CostAllocationQuery query) {
		List<CostAllocation> rows = costAllocationMapper.selectList(Wrappers.<CostAllocation>lambdaQuery()
			.eq(query.getExpenseType() != null, CostAllocation::getExpenseType, query.getExpenseType())
			.eq(query.getStoreId() != null, CostAllocation::getStoreId, query.getStoreId())
			.eq(query.getSkuId() != null, CostAllocation::getSkuId, query.getSkuId())
			.eq(StringUtils.hasText(query.getOrderNo()), CostAllocation::getOrderNo, query.getOrderNo())
			.ge(query.getDateFrom() != null, CostAllocation::getBizDate, query.getDateFrom())
			.le(query.getDateTo() != null, CostAllocation::getBizDate, query.getDateTo()));
		Map<Integer, BigDecimal> sum = new LinkedHashMap<>();
		Map<Integer, Long> count = new LinkedHashMap<>();
		for (CostAllocation row : rows) {
			sum.merge(row.getExpenseType(), nvl(row.getAllocAmount()), BigDecimal::add);
			count.merge(row.getExpenseType(), 1L, Long::sum);
		}
		return sum.entrySet().stream().map(entry -> {
			CostAllocationSummaryVO vo = new CostAllocationSummaryVO();
			vo.setExpenseType(entry.getKey());
			vo.setTotalAmount(entry.getValue().setScale(2, RoundingMode.HALF_UP));
			vo.setItemCount(count.getOrDefault(entry.getKey(), 0L));
			return vo;
		}).toList();
	}

	@Override
	public List<ForecastPointVO> forecast(ForecastQuery query) {
		int window = query.getWindowDays() == null || query.getWindowDays() <= 0 ? 7 : query.getWindowDays();
		int horizon = query.getHorizonDays() == null || query.getHorizonDays() <= 0 ? 7 : query.getHorizonDays();
		LocalDate maxDate = maxDailyDate(query.getStoreId(), query.getCategoryId(), query.getSkuId());
		List<ForecastPointVO> result = new ArrayList<>();
		if (maxDate == null) {
			return result;
		}
		LocalDate from = maxDate.minusDays(window - 1L);
		List<RptDailySales> rows = dailySalesMapper.selectList(Wrappers.<RptDailySales>lambdaQuery()
			.ge(RptDailySales::getStatDate, from)
			.le(RptDailySales::getStatDate, maxDate)
			.eq(query.getStoreId() != null, RptDailySales::getStoreId, query.getStoreId())
			.eq(query.getCategoryId() != null, RptDailySales::getCategoryId, query.getCategoryId())
			.eq(query.getSkuId() != null, RptDailySales::getSkuId, query.getSkuId()));
		Map<LocalDate, BigDecimal> byDate = new TreeMap<>();
		for (RptDailySales row : rows) {
			byDate.merge(row.getStatDate(), nvl(row.getSaleQty()), BigDecimal::add);
		}
		if (byDate.isEmpty()) {
			return result;
		}
		BigDecimal totalQty = byDate.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal avg = totalQty.divide(BigDecimal.valueOf(byDate.size()), 3, RoundingMode.HALF_UP);
		for (int i = 1; i <= horizon; i++) {
			ForecastPointVO vo = new ForecastPointVO();
			vo.setStatDate(maxDate.plusDays(i));
			vo.setStoreId(query.getStoreId());
			vo.setCategoryId(query.getCategoryId());
			vo.setSkuId(query.getSkuId());
			vo.setForecastQty(avg);
			vo.setBasis("移动平均(近" + byDate.size() + "日)");
			result.add(vo);
		}
		return result;
	}

	@Override
	public List<AlertVO> alerts(AlertQuery query) {
		int window = query.getWindowDays() == null || query.getWindowDays() <= 0 ? 7 : query.getWindowDays();
		int stockThreshold = query.getStockDaysThreshold() == null ? 3 : query.getStockDaysThreshold();
		int churnDrop = query.getChurnDropPercent() == null ? 30 : query.getChurnDropPercent();
		List<AlertVO> result = new ArrayList<>();
		result.addAll(stockAlerts(query.getStoreId(), window, stockThreshold));
		result.addAll(churnAlerts(query.getStoreId(), window, churnDrop));
		return result;
	}

	/** 库存预警：末次批次快照在库量 ÷ 窗口日均销量 < 阈值天数（库存不足/断货风险）。 */
	private List<AlertVO> stockAlerts(Long storeId, int window, int threshold) {
		List<AlertVO> alerts = new ArrayList<>();
		LocalDate maxDate = maxBatchDate(storeId);
		if (maxDate == null) {
			return alerts;
		}
		List<RptBatchWaste> wastes = batchWasteMapper.selectList(Wrappers.<RptBatchWaste>lambdaQuery()
			.eq(RptBatchWaste::getStatDate, maxDate)
			.eq(storeId != null, RptBatchWaste::getStoreId, storeId));
		Map<String, BigDecimal> stockMap = new LinkedHashMap<>();
		Map<String, Long> storeMap = new LinkedHashMap<>();
		Map<String, Long> skuMap = new LinkedHashMap<>();
		for (RptBatchWaste waste : wastes) {
			String key = waste.getStoreId() + "-" + waste.getSkuId();
			stockMap.merge(key, nvl(waste.getStockQty()), BigDecimal::add);
			storeMap.put(key, waste.getStoreId());
			skuMap.put(key, waste.getSkuId());
		}
		LocalDate from = maxDate.minusDays(window - 1L);
		List<RptDailySales> sales = dailySalesMapper.selectList(Wrappers.<RptDailySales>lambdaQuery()
			.ge(RptDailySales::getStatDate, from)
			.le(RptDailySales::getStatDate, maxDate)
			.eq(storeId != null, RptDailySales::getStoreId, storeId));
		Map<String, BigDecimal> qtyMap = new HashMap<>();
		Map<String, java.util.Set<LocalDate>> daysMap = new HashMap<>();
		for (RptDailySales sale : sales) {
			String key = sale.getStoreId() + "-" + sale.getSkuId();
			qtyMap.merge(key, nvl(sale.getSaleQty()), BigDecimal::add);
			daysMap.computeIfAbsent(key, k -> new java.util.HashSet<>()).add(sale.getStatDate());
		}
		BigDecimal thresholdBd = BigDecimal.valueOf(threshold);
		for (Map.Entry<String, BigDecimal> entry : stockMap.entrySet()) {
			String key = entry.getKey();
			BigDecimal qty = qtyMap.getOrDefault(key, BigDecimal.ZERO);
			java.util.Set<LocalDate> days = daysMap.get(key);
			int dayCount = days == null ? 0 : days.size();
			if (dayCount == 0 || qty.signum() <= 0) {
				continue;
			}
			BigDecimal avgDaily = qty.divide(BigDecimal.valueOf(dayCount), 3, RoundingMode.HALF_UP);
			if (avgDaily.signum() <= 0) {
				continue;
			}
			BigDecimal daysOfSupply = entry.getValue().divide(avgDaily, 2, RoundingMode.HALF_UP);
			if (daysOfSupply.compareTo(thresholdBd) >= 0) {
				continue;
			}
			boolean urgent = daysOfSupply.compareTo(BigDecimal.ONE) <= 0;
			AlertVO vo = new AlertVO();
			vo.setAlertType("STOCK_LOW");
			vo.setLevel(urgent ? "HIGH" : "MEDIUM");
			vo.setStoreId(storeMap.get(key));
			vo.setSkuId(skuMap.get(key));
			vo.setDimName("SKU-" + skuMap.get(key));
			vo.setStatDate(maxDate);
			vo.setMetricValue(daysOfSupply);
			vo.setThreshold(thresholdBd);
			vo.setSuggestion(urgent ? "库存告急，立即补货或暂停线上可售" : "库存偏低，尽快补货");
			alerts.add(vo);
		}
		return alerts;
	}

	/** 流失预警：门店会员购买人数较上一等长窗口下滑超过阈值（频次衰减代理指标）。 */
	private List<AlertVO> churnAlerts(Long storeId, int window, int dropPercent) {
		List<AlertVO> alerts = new ArrayList<>();
		LocalDate maxDate = maxDailyDate(storeId, null, null);
		if (maxDate == null) {
			return alerts;
		}
		LocalDate recentFrom = maxDate.minusDays(window - 1L);
		LocalDate prevTo = recentFrom.minusDays(1);
		LocalDate prevFrom = prevTo.minusDays(window - 1L);
		List<RptDailySales> rows = dailySalesMapper.selectList(Wrappers.<RptDailySales>lambdaQuery()
			.ge(RptDailySales::getStatDate, prevFrom)
			.le(RptDailySales::getStatDate, maxDate)
			.eq(storeId != null, RptDailySales::getStoreId, storeId));
		Map<Long, BigDecimal> recent = new LinkedHashMap<>();
		Map<Long, BigDecimal> prev = new LinkedHashMap<>();
		for (RptDailySales row : rows) {
			BigDecimal members = BigDecimal.valueOf(row.getMemberCount() == null ? 0 : row.getMemberCount());
			if (!row.getStatDate().isBefore(recentFrom)) {
				recent.merge(row.getStoreId(), members, BigDecimal::add);
			}
			else {
				prev.merge(row.getStoreId(), members, BigDecimal::add);
			}
		}
		BigDecimal thresholdBd = BigDecimal.valueOf(dropPercent);
		for (Map.Entry<Long, BigDecimal> entry : prev.entrySet()) {
			BigDecimal prevTotal = entry.getValue();
			if (prevTotal.signum() <= 0) {
				continue;
			}
			BigDecimal recentTotal = recent.getOrDefault(entry.getKey(), BigDecimal.ZERO);
			BigDecimal drop = prevTotal.subtract(recentTotal)
				.multiply(BigDecimal.valueOf(100))
				.divide(prevTotal, 2, RoundingMode.HALF_UP);
			if (drop.compareTo(thresholdBd) < 0) {
				continue;
			}
			AlertVO vo = new AlertVO();
			vo.setAlertType("CHURN_RISK");
			vo.setLevel(drop.compareTo(BigDecimal.valueOf(50)) >= 0 ? "HIGH" : "MEDIUM");
			vo.setStoreId(entry.getKey());
			vo.setDimName("门店-" + entry.getKey());
			vo.setStatDate(maxDate);
			vo.setMetricValue(drop);
			vo.setThreshold(thresholdBd);
			vo.setSuggestion("会员购买活跃下滑，建议唤醒触达并复盘流失原因");
			alerts.add(vo);
		}
		return alerts;
	}

	private LocalDate maxDailyDate(Long storeId, Long categoryId, Long skuId) {
		List<Map<String, Object>> rows = dailySalesMapper.selectMaps(Wrappers.<RptDailySales>query()
			.select("MAX(stat_date) AS d")
			.eq(storeId != null, "store_id", storeId)
			.eq(categoryId != null, "category_id", categoryId)
			.eq(skuId != null, "sku_id", skuId));
		if (rows == null || rows.isEmpty()) {
			return null;
		}
		Object value = rows.get(0).get("d");
		return value == null ? null : toLocalDate(value);
	}

	private LocalDate maxBatchDate(Long storeId) {
		List<Map<String, Object>> rows = batchWasteMapper.selectMaps(Wrappers.<RptBatchWaste>query()
			.select("MAX(stat_date) AS d")
			.eq(storeId != null, "store_id", storeId));
		if (rows == null || rows.isEmpty()) {
			return null;
		}
		Object value = rows.get(0).get("d");
		return value == null ? null : toLocalDate(value);
	}

	private String buildAllocKey(String sourceRef, Integer expenseType, Long storeId, Long skuId, int index) {
		String src = sourceRef != null ? sourceRef : "TS" + System.currentTimeMillis() + "-" + index;
		String key = src + "|" + expenseType + "|" + (storeId == null ? 0 : storeId) + "|"
				+ (skuId == null ? "L" + index : skuId);
		return key.length() > 80 ? "H" + Integer.toHexString(key.hashCode()) + "-" + index : key;
	}

	private String nextAllocNo() {
		return "CA" + System.currentTimeMillis()
				+ String.format("%04d", java.util.concurrent.ThreadLocalRandom.current().nextInt(10000));
	}

	private CostAllocationVO toCostAllocationVO(CostAllocation row) {
		CostAllocationVO vo = new CostAllocationVO();
		vo.setId(row.getId());
		vo.setAllocNo(row.getAllocNo());
		vo.setBizDate(row.getBizDate());
		vo.setExpenseType(row.getExpenseType());
		vo.setSourceRef(row.getSourceRef());
		vo.setOrderId(row.getOrderId());
		vo.setOrderNo(row.getOrderNo());
		vo.setStoreId(row.getStoreId());
		vo.setSkuId(row.getSkuId());
		vo.setAllocBasis(row.getAllocBasis());
		vo.setBaseAmount(row.getBaseAmount());
		vo.setAllocRatio(row.getAllocRatio());
		vo.setAllocAmount(row.getAllocAmount());
		vo.setTotalAmount(row.getTotalAmount());
		vo.setCreateTime(row.getCreateTime());
		return vo;
	}

	private BiMetric requireMetric(String metricCode) {
		BiMetric metric = biMetricMapper.selectOne(Wrappers.<BiMetric>lambdaQuery()
			.eq(BiMetric::getMetricCode, metricCode)
			.eq(BiMetric::getStatus, 1)
			.last("LIMIT 1"));
		if (metric == null) {
			throw new BizException(METRIC_NOT_FOUND, "指标不存在或已停用：" + metricCode);
		}
		return metric;
	}

	private BigDecimal computeMetricValue(BiMetric metric, LocalDate from, LocalDate to, Long storeId,
			Integer channel) {
		switch (metric.getMetricCode()) {
			case "BI001":
				return sumDaily(from, to, storeId, channel, "sale_amount");
			case "BI002":
				return wasteRate(from, to, storeId);
			case "BI003":
				return avgTurnover(from, to, storeId);
			default:
				return typeValue(metric, from, to, storeId, channel);
		}
	}

	private BigDecimal typeValue(BiMetric metric, LocalDate from, LocalDate to, Long storeId, Integer channel) {
		String type = metric.getMetricType();
		if ("SALES".equals(type)) {
			return sumDaily(from, to, storeId, channel, "sale_amount");
		}
		if ("PROFIT".equals(type)) {
			return sumDaily(from, to, storeId, channel, "gross_profit");
		}
		if ("WASTE".equals(type)) {
			return sumDaily(from, to, storeId, channel, "waste_amount");
		}
		if ("STOCK".equals(type)) {
			return avgTurnover(from, to, storeId);
		}
		if ("MEMBER".equals(type)) {
			return sumDaily(from, to, storeId, channel, "member_count");
		}
		return BigDecimal.ZERO;
	}

	private BigDecimal sumDaily(LocalDate from, LocalDate to, Long storeId, Integer channel, String column) {
		List<Map<String, Object>> rows = dailySalesMapper.selectMaps(Wrappers.<RptDailySales>query()
			.select("COALESCE(SUM(" + column + "), 0) AS v")
			.ge(from != null, "stat_date", from)
			.le(to != null, "stat_date", to)
			.eq(storeId != null, "store_id", storeId)
			.eq(channel != null, "channel", channel));
		return firstDecimal(rows, "v");
	}

	private BigDecimal wasteRate(LocalDate from, LocalDate to, Long storeId) {
		List<Map<String, Object>> rows = batchWasteMapper.selectMaps(Wrappers.<RptBatchWaste>query()
			.select("COALESCE(SUM(waste_qty), 0) AS wq", "COALESCE(SUM(in_qty), 0) AS iq")
			.ge(from != null, "stat_date", from)
			.le(to != null, "stat_date", to)
			.eq(storeId != null, "store_id", storeId));
		if (rows.isEmpty()) {
			return BigDecimal.ZERO;
		}
		BigDecimal wasteQty = toDecimal(rows.get(0).get("wq"));
		BigDecimal inQty = toDecimal(rows.get(0).get("iq"));
		if (inQty.signum() == 0) {
			return BigDecimal.ZERO;
		}
		return wasteQty.multiply(BigDecimal.valueOf(100)).divide(inQty, 2, RoundingMode.HALF_UP);
	}

	private BigDecimal avgTurnover(LocalDate from, LocalDate to, Long storeId) {
		List<Map<String, Object>> rows = batchWasteMapper.selectMaps(Wrappers.<RptBatchWaste>query()
			.select("COALESCE(AVG(turnover_days), 0) AS v")
			.ge(from != null, "stat_date", from)
			.le(to != null, "stat_date", to)
			.eq(storeId != null, "store_id", storeId));
		return firstDecimal(rows, "v");
	}

	private boolean useWasteTable(BiMetric metric) {
		String type = metric.getMetricType();
		return "WASTE".equals(type) || "STOCK".equals(type);
	}

	private String resolveDimensionColumn(String dimension, boolean wasteTable) {
		String dim = dimension == null ? "store" : dimension.trim().toLowerCase();
		switch (dim) {
			case "category":
				return wasteTable ? "sku_id" : "category_id";
			case "channel":
				return wasteTable ? "store_id" : "channel";
			case "time":
			case "day":
			case "date":
				return "stat_date";
			case "region":
				return wasteTable ? "store_id" : "region";
			case "sku":
				return "sku_id";
			case "supplier":
				return wasteTable ? "supplier_id" : "store_id";
			case "batch":
				return wasteTable ? "batch_id" : "store_id";
			case "store":
			default:
				return "store_id";
		}
	}

	private String dailyValueExpr(BiMetric metric) {
		String type = metric.getMetricType();
		if ("MEMBER".equals(type)) {
			return "SUM(member_count)";
		}
		if ("PROFIT".equals(type)) {
			return "SUM(gross_profit)";
		}
		if ("STOCKOUT".equals(type)) {
			return "SUM(order_count)";
		}
		return "SUM(sale_amount)";
	}

	private String wasteValueExpr(BiMetric metric) {
		return "STOCK".equals(metric.getMetricType()) ? "AVG(turnover_days)" : "SUM(waste_amount)";
	}

	private BigDecimal firstDecimal(List<Map<String, Object>> rows, String key) {
		if (rows == null || rows.isEmpty()) {
			return BigDecimal.ZERO;
		}
		return toDecimal(rows.get(0).get(key));
	}

	private BigDecimal toDecimal(Object value) {
		if (value == null) {
			return BigDecimal.ZERO;
		}
		return new BigDecimal(value.toString());
	}

	private BigDecimal safeRatio(BigDecimal numerator, BigDecimal denominator) {
		if (numerator == null || denominator == null || denominator.signum() == 0) {
			return BigDecimal.ZERO;
		}
		return numerator.divide(denominator, 4, RoundingMode.HALF_UP);
	}

	private LocalDate toLocalDate(Object value) {
		if (value == null) {
			return null;
		}
		if (value instanceof LocalDate date) {
			return date;
		}
		String text = value.toString().trim();
		return text.isEmpty() ? null : LocalDate.parse(text);
	}

	private Long toLong(Object value) {
		if (value == null || value.toString().isBlank()) {
			return null;
		}
		if (value instanceof Number number) {
			return number.longValue();
		}
		return Long.valueOf(value.toString().trim());
	}

	private Integer toInteger(Object value) {
		if (value == null || value.toString().isBlank()) {
			return null;
		}
		if (value instanceof Number number) {
			return number.intValue();
		}
		return Integer.valueOf(value.toString().trim());
	}

	private List<RptDailySales> loadDailyRows(LocalDate from, LocalDate to, Long storeId, Integer channel) {
		return dailySalesMapper.selectList(Wrappers.<RptDailySales>lambdaQuery()
			.ge(from != null, RptDailySales::getStatDate, from)
			.le(to != null, RptDailySales::getStatDate, to)
			.eq(storeId != null, RptDailySales::getStoreId, storeId)
			.eq(channel != null, RptDailySales::getChannel, channel));
	}

	private LocalDate latestStatDate() {
		RptDailySales latest = dailySalesMapper.selectOne(Wrappers.<RptDailySales>lambdaQuery()
			.orderByDesc(RptDailySales::getStatDate)
			.last("LIMIT 1"));
		return latest == null ? null : latest.getStatDate();
	}

	private BigDecimal sum(List<RptDailySales> rows, java.util.function.Function<RptDailySales, BigDecimal> getter) {
		return rows.stream().map(getter).map(this::nvl).reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	private BigDecimal nvl(BigDecimal value) {
		return value == null ? BigDecimal.ZERO : value;
	}

	private BigDecimal ratio(BigDecimal numerator, BigDecimal denominator) {
		if (denominator == null || denominator.signum() == 0 || numerator == null) {
			return BigDecimal.ZERO;
		}
		return numerator.multiply(BigDecimal.valueOf(100))
			.divide(denominator, 2, RoundingMode.HALF_UP);
	}

	private MetricVO toVO(BiMetric metric) {
		MetricVO vo = new MetricVO();
		vo.setId(metric.getId());
		vo.setMetricCode(metric.getMetricCode());
		vo.setMetricName(metric.getMetricName());
		vo.setMetricType(metric.getMetricType());
		vo.setCalcFormula(metric.getCalcFormula());
		vo.setUnit(metric.getUnit());
		vo.setDimJson(metric.getDimJson());
		vo.setSourceTables(metric.getSourceTables());
		vo.setRefreshFreq(metric.getRefreshFreq());
		vo.setOwnerDept(metric.getOwnerDept());
		vo.setVersion(metric.getVersion());
		vo.setStatus(metric.getStatus());
		vo.setCreateTime(metric.getCreateTime());
		return vo;
	}

	private WastageRow toWastageRow(RptBatchWaste row) {
		WastageRow vo = new WastageRow();
		vo.setStatDate(row.getStatDate());
		vo.setStoreId(row.getStoreId());
		vo.setBatchId(row.getBatchId());
		vo.setSkuId(row.getSkuId());
		vo.setSupplierId(row.getSupplierId());
		vo.setInQty(row.getInQty());
		vo.setWasteQty(row.getWasteQty());
		vo.setWasteAmount(row.getWasteAmount());
		vo.setLossRatio(row.getLossRatio());
		vo.setStockAgeDays(row.getStockAgeDays());
		vo.setRemainingDays(row.getRemainingDays());
		vo.setExpireQty(row.getExpireQty());
		return vo;
	}

}
