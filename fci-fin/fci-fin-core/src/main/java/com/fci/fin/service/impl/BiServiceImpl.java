package com.fci.fin.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.fin.dto.BiDtos.BatchWasteUpsertCmd;
import com.fci.fin.dto.BiDtos.DailySalesRow;
import com.fci.fin.dto.BiDtos.DailySalesUpsertCmd;
import com.fci.fin.dto.BiDtos.DashboardVO;
import com.fci.fin.dto.BiDtos.MetricQuery;
import com.fci.fin.dto.BiDtos.MetricVO;
import com.fci.fin.dto.BiDtos.SalesQuery;
import com.fci.fin.dto.BiDtos.TopSku;
import com.fci.fin.dto.BiDtos.WastageQuery;
import com.fci.fin.dto.BiDtos.WastageRow;
import com.fci.fin.entity.BiMetric;
import com.fci.fin.entity.RptBatchWaste;
import com.fci.fin.entity.RptDailySales;
import com.fci.fin.mapper.BiMetricMapper;
import com.fci.fin.mapper.RptBatchWasteMapper;
import com.fci.fin.mapper.RptDailySalesMapper;
import com.fci.fin.service.BiService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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

	private final BiMetricMapper biMetricMapper;

	private final RptDailySalesMapper dailySalesMapper;

	private final RptBatchWasteMapper batchWasteMapper;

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
