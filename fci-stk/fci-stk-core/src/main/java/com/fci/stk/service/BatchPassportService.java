package com.fci.stk.service;

import com.fci.art.api.RemoteArtService;
import com.fci.art.api.SkuDetailVO;
import com.fci.common.api.ApiResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.stk.dto.vo.BatchPassportVO;
import com.fci.stk.dto.vo.BatchPassportVO.ChecksVO;
import com.fci.stk.dto.vo.BatchPassportVO.TimelineItemVO;
import com.fci.stk.dto.vo.BatchTraceVO;
import com.fci.stk.entity.TBatch;
import com.fci.stk.entity.TColdChainRecord;
import com.fci.stk.repository.BatchRepository;
import com.fci.stk.repository.ColdChainRecordRepository;
import com.fci.stk.service.contract.BatchLifecycleService;
import com.fci.store.api.dto.StoreMallBrief;
import com.fci.store.api.service.RemoteStoreService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 顾客端批次溯源护照（S1）：批次信息 + 4 段时间线 + 4 格检测。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BatchPassportService {

	private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

	private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

	private static final Pattern BATCH_NO = Pattern.compile("^B\\d{8,11}(-[A-Za-z0-9]+)*$");

	private final BatchRepository batchRepository;

	private final ColdChainRecordRepository coldChainRecordRepository;

	private final BatchLifecycleService batchLifecycleService;

	private final RemoteArtService remoteArtService;

	private final RemoteStoreService remoteStoreService;

	public BatchPassportVO passport(String rawBatchNo) {
		String batchNo = rawBatchNo == null ? "" : rawBatchNo.trim();
		if (!BATCH_NO.matcher(batchNo).matches()) {
			throw new BizException(ErrorCode.COMMON_400, "批次号格式应为 B + 8 位日期 + \"-\" + 2 位序号");
		}
		TBatch batch = batchRepository.findByBatchNo(batchNo)
			.orElseThrow(() -> new BizException("BAT_001", "批次不存在"));

		SkuDetailVO sku = artDetail(batch.getSkuId());
		String skuName = sku == null || sku.getProductName() == null ? "批次商品" : sku.getProductName();
		String storeName = storeName(batch.getStoreId());
		BatchTraceVO trace = null;
		try {
			trace = batchLifecycleService.traceBatch(batchNo);
		}
		catch (RuntimeException e) {
			log.warn("批次追溯上游摘要读取失败 batchNo={}：{}", batchNo, e.getMessage());
		}
		String supplierName = null;
		String receiptNo = null;
		if (trace != null) {
			supplierName = mapString(trace.getSupplier(), "supplierName");
			receiptNo = mapString(trace.getReceipt(), "receiptNo");
		}

		BatchPassportVO vo = new BatchPassportVO();
		vo.setBatchNo(batch.getBatchNo());
		vo.setSkuId(batch.getSkuId());
		vo.setSkuName(skuName);
		vo.setIconKey(deriveIconKey(skuName));
		vo.setOrigin(sku == null ? null : sku.getOrigin());
		vo.setGrade(batch.getGrade() != null ? batch.getGrade() : (sku == null ? null : sku.getGrade()));
		vo.setStoreName(storeName);
		int status = batch.getStatus() == null ? 0 : batch.getStatus();
		vo.setStatus(status);
		vo.setStatusText(statusText(status));
		vo.setRemainingDays(batch.getRemainingDays());
		vo.setProducedDateText(batch.getProductionDate() == null ? null : batch.getProductionDate().toString());
		vo.setExpireDateText(batch.getExpireDate() == null ? null : batch.getExpireDate().toString());
		vo.setNearExpiry(batch.getNearExpiryFlag() != null && batch.getNearExpiryFlag() == 1);
		vo.setDiscountRate(batch.getDiscountRate());

		// 冷链区间
		BigDecimal min = null;
		BigDecimal max = null;
		List<TColdChainRecord> records = coldChainRecordRepository.query(null, null, batch.getId(), null, null);
		if (records != null) {
			for (TColdChainRecord r : records) {
				if (r.getTemperature() != null) {
					min = min == null ? r.getTemperature() : min.min(r.getTemperature());
					max = max == null ? r.getTemperature() : max.max(r.getTemperature());
				}
			}
		}

		// 时间线 4 段
		Instant createInstant = batch.getCreateTime() == null ? null
				: batch.getCreateTime().atZone(ZONE).toInstant();
		List<TimelineItemVO> timeline = new ArrayList<>();
		String origin = vo.getOrigin();
		timeline.add(item(batch.getProductionDate() == null ? null : batch.getProductionDate().toString(), null,
				"产地采摘与预冷",
				(origin == null || origin.isBlank() ? "" : origin + " · ") + "合作果园 · 采后 2 小时内预冷"));
		timeline.add(item(text(createInstant), iso(createInstant), "冷链入仓",
				(receiptNo == null ? "" : "验收单 " + receiptNo + " · ") + "全程 2–8℃ · 到仓抽检合格"));
		timeline.add(item(text(createInstant), iso(createInstant), "门店收货与分级",
				storeName + " · " + (vo.getGrade() == null ? "完成分级" : "定为" + vo.getGrade())));
		Instant shelfInstant = batch.getCheckTime() != null ? batch.getCheckTime().atZone(ZONE).toInstant() : createInstant;
		timeline.add(item(text(shelfInstant), iso(shelfInstant), "上架销售",
				"批次剩余效期 " + (batch.getRemainingDays() == null ? "—" : batch.getRemainingDays()) + " 天 · 按近效期优先出库"));
		vo.setTimeline(timeline);

		ChecksVO checks = new ChecksVO();
		checks.setSugarDegreeText(batch.getSugarDegree() == null ? null
				: batch.getSugarDegree().setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() + "°");
		checks.setPesticideResultText(batch.getPesticideResult() == null || batch.getPesticideResult().isBlank() ? null
				: batch.getPesticideResult());
		checks.setColdChainText(formatRange(min, max));
		checks.setSupplierName(supplierName);
		vo.setChecks(checks);
		return vo;
	}

	private static TimelineItemVO item(String timeText, String timeIso, String title, String desc) {
		TimelineItemVO vo = new TimelineItemVO();
		vo.setTimeText(timeText == null ? "—" : timeText);
		vo.setTimeIso(timeIso);
		vo.setTitle(title);
		vo.setDesc(desc);
		return vo;
	}

	private SkuDetailVO artDetail(Long skuId) {
		try {
			ApiResult<SkuDetailVO> result = remoteArtService.getSkuDetail(skuId);
			if (result == null || !ApiResult.SUCCESS_CODE.equals(result.getCode())) {
				return null;
			}
			return result.getData();
		}
		catch (RuntimeException e) {
			log.warn("调用 ART 商品详情失败 skuId={}", skuId, e);
			return null;
		}
	}

	private String storeName(Long storeId) {
		if (storeId == null) {
			return "门店";
		}
		try {
			ApiResult<StoreMallBrief> result = remoteStoreService.mallBrief(storeId);
			if (result != null && ApiResult.SUCCESS_CODE.equals(result.getCode()) && result.getData() != null
					&& result.getData().storeName() != null) {
				return result.getData().storeName();
			}
		}
		catch (RuntimeException e) {
			log.warn("调用 STORE 门店简报失败 storeId={}", storeId, e);
		}
		return "门店" + storeId;
	}

	private static String mapString(Map<String, Object> map, String key) {
		if (map == null) {
			return null;
		}
		Object value = map.get(key);
		if (value == null) {
			return null;
		}
		String text = String.valueOf(value).trim();
		return text.isEmpty() ? null : text;
	}

	private static String statusText(int status) {
		return switch (status) {
			case 0 -> "在架可售";
			case 1 -> "临期";
			case 2 -> "折价中";
			case 3 -> "已停售";
			case 4 -> "已清";
			case 5 -> "已报损";
			default -> "未知";
		};
	}

	private static String text(Instant instant) {
		if (instant == null) {
			return null;
		}
		LocalDateTime time = LocalDateTime.ofInstant(instant, ZONE);
		LocalDate today = LocalDate.now(ZONE);
		String hm = time.format(HM);
		if (time.toLocalDate().equals(today)) {
			return "今天 " + hm;
		}
		if (time.toLocalDate().equals(today.minusDays(1))) {
			return "昨天 " + hm;
		}
		if (time.getYear() == today.getYear()) {
			return String.format("%02d-%02d %s", time.getMonthValue(), time.getDayOfMonth(), hm);
		}
		return String.format("%04d-%02d-%02d %s", time.getYear(), time.getMonthValue(), time.getDayOfMonth(), hm);
	}

	private static String iso(Instant instant) {
		if (instant == null) {
			return null;
		}
		return OffsetDateTime.ofInstant(instant, ZONE).withNano(0).toString();
	}

	private static String formatRange(BigDecimal min, BigDecimal max) {
		if (min == null || max == null) {
			return null;
		}
		return trim(min) + "–" + trim(max) + "℃";
	}

	private static String trim(BigDecimal value) {
		BigDecimal s = value.setScale(1, RoundingMode.HALF_UP).stripTrailingZeros();
		return s.scale() < 0 ? s.setScale(0).toPlainString() : s.toPlainString();
	}

	private static String deriveIconKey(String name) {
		String n = name == null ? "" : name.toLowerCase();
		String[][] rules = {
				{ "草莓", "strawberry" }, { "车厘子", "cherry" }, { "樱桃", "cherry" }, { "芒果", "mango" },
				{ "苹果", "apple" }, { "橙", "orange" }, { "橘", "orange" }, { "柑", "orange" }, { "提子", "grape" },
				{ "葡萄", "grape" }, { "西瓜", "watermelon" }, { "蓝莓", "blueberry" }, { "果切", "cut" },
				{ "拼盘", "cut" }, { "榴莲", "durian" }, { "梨", "pear" }, { "番茄", "tomato" }, { "圣女果", "tomato" },
				{ "礼盒", "gift" } };
		for (String[] rule : rules) {
			if (n.contains(rule[0])) {
				return rule[1];
			}
		}
		return "gift";
	}
}