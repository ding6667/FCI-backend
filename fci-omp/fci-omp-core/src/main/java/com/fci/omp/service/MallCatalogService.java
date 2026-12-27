package com.fci.omp.service;

import com.fci.art.api.CategoryBriefVO;
import com.fci.art.api.PriceCalcResultVO;
import com.fci.art.api.RemoteArtService;
import com.fci.art.api.SkuDetailVO;
import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.crm.api.RemoteCrmService;
import com.fci.crm.dto.MemberDtos.MemberSnapshotVO;
import com.fci.omp.dto.mall.MallDtos.CartItemVO;
import com.fci.omp.dto.mall.MallDtos.CartVO;
import com.fci.omp.dto.mall.MallDtos.CategoryChipVO;
import com.fci.omp.dto.mall.MallDtos.FreshBriefVO;
import com.fci.omp.dto.mall.MallDtos.HeroVO;
import com.fci.omp.dto.mall.MallDtos.HomeMetaVO;
import com.fci.omp.dto.mall.MallDtos.MallHomeVO;
import com.fci.omp.dto.mall.MallDtos.MallStoreVO;
import com.fci.omp.dto.mall.MallDtos.ProductCardVO;
import com.fci.omp.dto.mall.MallDtos.ProductDetailVO;
import com.fci.omp.dto.mall.MallDtos.ProductMetaVO;
import com.fci.omp.entity.ChannelAlloc;
import com.fci.omp.entity.OmpMallSkuMeta;
import com.fci.omp.repository.ChannelAllocRepository;
import com.fci.omp.repository.OmpMallSkuMetaRepository;
import com.fci.stk.api.NearestBatchVO;
import com.fci.stk.api.RemoteStkBatchService;
import com.fci.store.api.dto.StoreMallBrief;
import com.fci.store.api.service.RemoteStoreService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 顾客端线上目录：商品卡片装配（ART 计价 + STK 最近批次 + OMP 渠道可售量 + 展示元数据）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MallCatalogService {

	private static final BigDecimal ZERO = BigDecimal.ZERO;

	private final RemoteArtService remoteArtService;

	private final RemoteStkBatchService remoteStkBatchService;

	private final RemoteStoreService remoteStoreService;

	private final RemoteCrmService remoteCrmService;

	private final OmpMallSkuMetaRepository metaRepository;

	private final ChannelAllocRepository channelAllocRepository;

	private final JdbcTemplate jdbcTemplate;

	@Value("${fci.omp.mall.weather-text:}")
	private String weatherText;

	@Value("${fci.omp.mall.arrive-text:06:00 到仓}")
	private String arriveText;

	@Value("${fci.omp.mall.default-store-id:0}")
	private long defaultStoreId;

	/* ---------------- O1 首页 ---------------- */

	public MallHomeVO home(Long storeId, long memberId) {
		MallStoreVO store = resolveStore(storeId);
		List<CategoryBriefVO> categories = listCategories();
		List<SkuDetailVO> skus = searchSkus(store.getStoreId(), null, null, 1, 200);
		BigDecimal discountRate = memberDiscountRate(memberId);

		Map<Long, BigDecimal> sellable = loadStoreSellable(store.getStoreId());
		Map<Long, OmpMallSkuMeta> metas = loadMetas(skus.stream().map(SkuDetailVO::getSkuId).toList());
		Map<Long, NearestBatchVO> batches = loadBatches(skus.stream().map(SkuDetailVO::getSkuId).toList(),
				store.getStoreId());

		List<ProductCardVO> products = new ArrayList<>();
		for (SkuDetailVO sku : skus) {
			ProductCardVO card = assemble(sku, store, sellable.getOrDefault(sku.getSkuId(), ZERO),
					batches.get(sku.getSkuId()), metas.get(sku.getSkuId()), discountRate,
					tryCalcPrice(sku.getSkuId(), store.getStoreId(), memberId));
			if (card != null && card.getSellableQty() != null && card.getSellableQty().signum() > 0) {
				products.add(card);
			}
		}

		Map<Long, Integer> countByCategory = new LinkedHashMap<>();
		for (ProductCardVO p : products) {
			if (p.getCategoryId() != null) {
				countByCategory.merge(p.getCategoryId(), 1, Integer::sum);
			}
		}
		List<CategoryChipVO> chips = categories.stream().map(c -> {
			CategoryChipVO chip = new CategoryChipVO();
			chip.setCategoryId(c.getCategoryId());
			chip.setCategoryName(c.getCategoryName());
			chip.setCount(countByCategory.getOrDefault(c.getCategoryId(), 0));
			return chip;
		}).toList();

		MallHomeVO vo = new MallHomeVO();
		vo.setStore(store);
		vo.setCategories(chips);
		vo.setProducts(products);
		vo.setHero(buildHero(store.getStoreId(), products, metas));
		vo.setFresh(buildFresh(products));
		HomeMetaVO homeMeta = new HomeMetaVO();
		homeMeta.setCount(products.size());
		homeMeta.setArriveText(arriveText);
		vo.setMeta(homeMeta);
		return vo;
	}

	private HeroVO buildHero(Long storeId, List<ProductCardVO> products, Map<Long, OmpMallSkuMeta> metas) {
		ProductCardVO pick = null;
		try {
			LocalDateTime now = LocalDateTime.now();
			List<Long> slotSku = jdbcTemplate.queryForList(
					"SELECT sku_id FROM omp_campaign_slot WHERE slot_type=1 AND status=1 AND (store_id=? OR store_id=0) "
							+ "AND start_time<=? AND end_time>=? ORDER BY sort_order, id LIMIT 1",
					Long.class, storeId, now, now);
			if (!slotSku.isEmpty() && slotSku.get(0) != null) {
				Long skuId = slotSku.get(0);
				pick = products.stream().filter(p -> skuId.equals(p.getSkuId())).findFirst().orElse(null);
			}
		}
		catch (RuntimeException e) {
			log.warn("读取首页头茬投放位失败 storeId={}", storeId, e);
		}
		if (pick == null && !products.isEmpty()) {
			pick = products.get(0);
		}
		if (pick == null) {
			return null;
		}
		OmpMallSkuMeta meta = metas.get(pick.getSkuId());
		HeroVO hero = new HeroVO();
		hero.setSkuId(pick.getSkuId());
		hero.setKicker("TODAY'S PICK · 头茬鲜果");
		hero.setTitle(pick.getName());
		String desc = meta != null && meta.getHeroDesc() != null && !meta.getHeroDesc().isBlank() ? meta.getHeroDesc()
				: (pick.getDesc() != null && !pick.getDesc().isBlank() ? pick.getDesc() : pick.getSpec());
		hero.setDesc(desc);
		hero.setPrice(pick.getListPrice());
		hero.setUnit(pick.getUnit());
		hero.setStampText(meta != null && meta.getHeroStamp() != null && !meta.getHeroStamp().isBlank()
				? meta.getHeroStamp() : "FRESH");
		return hero;
	}

	private FreshBriefVO buildFresh(List<ProductCardVO> products) {
		List<ProductCardVO> freshList = products.stream()
			.filter(p -> p.getMeta() != null && Boolean.TRUE.equals(p.getMeta().getFresh()))
			.sorted(Comparator.comparing(p -> p.getMeta().getArriveTime() == null ? "99:99" : p.getMeta().getArriveTime()))
			.toList();
		List<String> arrivedNames = freshList.stream().map(ProductCardVO::getName).toList();
		List<String> seasonNames = products.stream()
			.filter(p -> p.getMeta() != null && Boolean.TRUE.equals(p.getMeta().getSeason()))
			.map(ProductCardVO::getName)
			.toList();
		FreshBriefVO fresh = new FreshBriefVO();
		fresh.setWeatherText(weatherText == null || weatherText.isBlank() ? null : weatherText);
		fresh.setTodayBatchCount(arrivedNames.size());
		fresh.setArrivedNames(arrivedNames);
		fresh.setSeasonNames(seasonNames);
		fresh.setTotalSku(products.size());
		fresh.setDefaultBatchNo(products.isEmpty() ? null : products.get(0).getBatchNo());
		return fresh;
	}

	/* ---------------- O2 商品列表 ---------------- */

	public PageResult<ProductCardVO> products(Long storeId, Long categoryId, String keyword, int pageNum, int pageSize,
			long memberId) {
		MallStoreVO store = resolveStore(storeId);
		int page = Math.max(1, pageNum);
		int size = Math.min(Math.max(1, pageSize), 200);
		List<SkuDetailVO> skus = searchSkus(store.getStoreId(), keyword, categoryId, page, size);
		BigDecimal discountRate = memberDiscountRate(memberId);
		Map<Long, BigDecimal> sellable = loadStoreSellable(store.getStoreId());
		Map<Long, OmpMallSkuMeta> metas = loadMetas(skus.stream().map(SkuDetailVO::getSkuId).toList());
		Map<Long, NearestBatchVO> batches = loadBatches(skus.stream().map(SkuDetailVO::getSkuId).toList(),
				store.getStoreId());
		List<ProductCardVO> records = skus.stream()
			.map(sku -> assemble(sku, store, sellable.getOrDefault(sku.getSkuId(), ZERO), batches.get(sku.getSkuId()),
					metas.get(sku.getSkuId()), discountRate, tryCalcPrice(sku.getSkuId(), store.getStoreId(), memberId)))
			.filter(Objects::nonNull)
			.filter(card -> card.getSellableQty() != null && card.getSellableQty().signum() > 0)
			.toList();
		return PageResult.of(records, records.size(), page, size);
	}

	/* ---------------- O3 商品详情 ---------------- */

	public ProductDetailVO productDetail(Long skuId, Long storeId, long memberId) {
		if (skuId == null) {
			throw new BizException(ErrorCode.COMMON_404, "商品不存在或已下架");
		}
		SkuDetailVO sku = getSkuDetail(skuId);
		if (sku == null) {
			throw new BizException(ErrorCode.COMMON_404, "商品不存在或已下架");
		}
		MallStoreVO store = resolveStore(storeId);
		PriceCalcResultVO price = tryCalcPrice(skuId, store.getStoreId(), memberId);
		if (price == null) {
			throw new BizException(ErrorCode.COMMON_404, "商品不存在或已下架");
		}
		BigDecimal discountRate = memberDiscountRate(memberId);
		OmpMallSkuMeta meta = metaRepository.findById(skuId).orElse(null);
		NearestBatchVO batch = tryNearestBatch(skuId, store.getStoreId());
		BigDecimal sellable = loadStoreSellable(store.getStoreId()).getOrDefault(skuId, ZERO);
		ProductCardVO card = assemble(sku, store, sellable, batch, meta, discountRate, price);
		if (card == null) {
			throw new BizException(ErrorCode.COMMON_404, "商品不存在或已下架");
		}
		ProductDetailVO vo = new ProductDetailVO();
		copyCard(card, vo);
		BigDecimal memberPrice = card.getMemberPrice();
		if (Boolean.TRUE.equals(card.getNearExpiry())) {
			vo.setPriceNote("临期价不叠加会员折扣");
		}
		else if (memberPrice != null) {
			vo.setPriceNote("会员价 ¥" + memberPrice.setScale(2, RoundingMode.HALF_UP).toPlainString());
		}
		else {
			vo.setPriceNote("会员价以等级折扣为准");
		}
		vo.setFinePrint(Boolean.TRUE.equals(card.getLoose())
				? "散称商品线上按下单预估重量结算，门店实称后按「多退少不补」处理；金额按 0.01 元舍入。"
				: "门店将按批次剩余效期升序出库；如需了解产地与检测信息，可查看批次溯源。");
		return vo;
	}

	/* ---------------- O10 门店列表 ---------------- */

	public List<MallStoreVO> stores() {
		List<StoreMallBrief> list = mallList();
		// 只返回已接入顾客端目录（omp_mall_sku_meta）且当前有可售量的门店，避免切到空店
		Set<Long> mallSkuIds = metaRepository.findAll().stream()
			.map(OmpMallSkuMeta::getSkuId)
			.collect(Collectors.toSet());
		List<StoreMallBrief> sellableStores = new ArrayList<>();
		for (StoreMallBrief brief : list) {
			if (brief.storeId() == null || !Integer.valueOf(1).equals(brief.status())) {
				continue;
			}
			Map<Long, BigDecimal> sellable = loadStoreSellable(brief.storeId());
			boolean hasMallSku = sellable.entrySet().stream()
				.anyMatch(e -> mallSkuIds.contains(e.getKey()) && e.getValue().compareTo(ZERO) > 0);
			if (hasMallSku) {
				sellableStores.add(brief);
			}
		}
		List<MallStoreVO> result = new ArrayList<>();
		long defaultId = defaultStoreId;
		boolean defaultAssigned = false;
		for (StoreMallBrief brief : sellableStores) {
			MallStoreVO vo = toStoreVO(brief);
			boolean isDefault = defaultId > 0 ? brief.storeId() == defaultId : !defaultAssigned;
			vo.setIsDefault(isDefault);
			if (isDefault) {
				defaultAssigned = true;
			}
			result.add(vo);
		}
		return result;
	}

	/**
	 * 解析顾客端默认门店：显式 storeId → 配置默认门店 → 营业门店列表第一个。
	 */
	public MallStoreVO resolveStore(Long storeId) {
		Long target = storeId;
		if (target == null && defaultStoreId > 0) {
			target = defaultStoreId;
		}
		if (target == null) {
			List<StoreMallBrief> list = mallList();
			if (list.isEmpty()) {
				throw new BizException(ErrorCode.COMMON_404, "门店不存在或未营业");
			}
			MallStoreVO vo = toStoreVO(list.get(0));
			vo.setIsDefault(true);
			return vo;
		}
		StoreMallBrief brief = mallBrief(target);
		if (brief == null || !Integer.valueOf(1).equals(brief.status())) {
			throw new BizException(ErrorCode.COMMON_404, "门店不存在或未营业");
		}
		MallStoreVO vo = toStoreVO(brief);
		vo.setIsDefault(true);
		return vo;
	}

	public MallStoreVO storeBrief(Long storeId) {
		StoreMallBrief brief = mallBrief(storeId);
		if (brief == null) {
			throw new BizException(ErrorCode.COMMON_404, "门店不存在或未营业");
		}
		return toStoreVO(brief);
	}

	/* ---------------- 购物袋共用：按 skuId 装配卡片 ---------------- */

	/**
	 * 按 SKU + 门店装配卡片；不可售/不存在返回 null。
	 */
	public ProductCardVO cardBySku(Long skuId, Long storeId, long memberId) {
		SkuDetailVO sku = getSkuDetail(skuId);
		if (sku == null) {
			return null;
		}
		PriceCalcResultVO price = tryCalcPrice(skuId, storeId, memberId);
		if (price == null) {
			return null;
		}
		MallStoreVO store = storeBrief(storeId);
		BigDecimal discountRate = memberDiscountRate(memberId);
		OmpMallSkuMeta meta = metaRepository.findById(skuId).orElse(null);
		NearestBatchVO batch = tryNearestBatch(skuId, storeId);
		BigDecimal sellable = loadStoreSellable(storeId).getOrDefault(skuId, ZERO);
		return assemble(sku, store, sellable, batch, meta, discountRate, price);
	}

	/**
	 * 纯装配（不做远程调用）：O4 购物袋批量使用。
	 */
	public ProductCardVO assemble(SkuDetailVO sku, MallStoreVO store, BigDecimal sellableQty, NearestBatchVO batch,
			OmpMallSkuMeta meta, BigDecimal discountRate, PriceCalcResultVO price) {
		if (sku == null || price == null) {
			return null;
		}
		if (price.getSellable() != null && !price.getSellable()) {
			return null;
		}
		ProductCardVO vo = new ProductCardVO();
		vo.setSkuId(sku.getSkuId());
		vo.setStoreId(store.getStoreId());
		vo.setStoreName(store.getStoreName());
		vo.setPickupOnly(!Boolean.TRUE.equals(store.getSupportsDelivery()));
		vo.setName(sku.getProductName() == null ? sku.getSkuName() : sku.getProductName());
		vo.setEn(meta == null ? null : blankToNull(meta.getEnName()));
		vo.setIconKey(meta != null && meta.getIconKey() != null && !meta.getIconKey().isBlank()
				? meta.getIconKey() : deriveIconKey(vo.getName()));
		vo.setImageUrl(blankToNull(sku.getMainImageUrl()));
		vo.setCategoryId(sku.getCategoryId());
		vo.setCategoryName(sku.getCategoryName());
		vo.setSpec(meta != null && meta.getSpecText() != null && !meta.getSpecText().isBlank()
				? meta.getSpecText() : fallbackSpec(sku.getSpecJson(), sku.getSaleUnit()));
		vo.setUnit(sku.getSaleUnit());
		vo.setLoose(sku.getWeighType() != null && sku.getWeighType() == 1);
		vo.setPinyin(sku.getPinyinCode());
		vo.setGrade(sku.getGrade());
		vo.setOrigin(sku.getOrigin());
		vo.setDesc(meta != null && meta.getStory() != null && !meta.getStory().isBlank() ? meta.getStory()
				: sku.getDescription());
		BigDecimal listPrice = sku.getPrice() == null ? ZERO : sku.getPrice();
		BigDecimal dealPrice = price.getUnitPrice() == null ? listPrice : price.getUnitPrice();
		int priceType = mapPriceType(price.getDiscountType());
		vo.setListPrice(listPrice.setScale(2, RoundingMode.HALF_UP));
		vo.setDealPrice(dealPrice.setScale(2, RoundingMode.HALF_UP));
		vo.setDealPriceType(priceType);
		vo.setNearExpiry(priceType == 5);
		BigDecimal memberPrice = null;
		if (priceType == 1) {
			memberPrice = vo.getDealPrice();
		}
		else if (priceType == 0 && discountRate != null && discountRate.compareTo(BigDecimal.ZERO) > 0
				&& discountRate.compareTo(BigDecimal.ONE) < 0) {
			memberPrice = listPrice.multiply(discountRate).setScale(2, RoundingMode.HALF_UP);
		}
		vo.setMemberPrice(memberPrice);
		vo.setBatchNo(batch == null ? null : batch.batchNo());
		vo.setRemainingDays(batch == null ? null : batch.remainingDays());
		vo.setSellableQty(sellableQty == null ? ZERO : sellableQty);
		applyBadge(vo, meta, batch);
		if (meta != null) {
			ProductMetaVO m = new ProductMetaVO();
			m.setVcMg(meta.getVcMg());
			m.setAiTag(blankToNull(meta.getAiTag()));
			m.setAiWhy(blankToNull(meta.getAiWhy()));
			m.setArriveTime(blankToNull(meta.getArriveTime()));
			m.setSeason(meta.getSeasonFlag() != null && meta.getSeasonFlag() == 1);
			m.setFresh(meta.getFreshFlag() != null && meta.getFreshFlag() == 1);
			vo.setMeta(m);
		}
		return vo;
	}

	private void applyBadge(ProductCardVO vo, OmpMallSkuMeta meta, NearestBatchVO batch) {
		if (Boolean.TRUE.equals(vo.getNearExpiry())) {
			BigDecimal rate = batch == null ? null : batch.discountRate();
			vo.setBadgeText(rate == null ? "临期特价" : "临期 " + formatZhe(rate) + " 折");
			vo.setBadgeType("expiry");
			return;
		}
		if (meta != null && meta.getBadgeText() != null && !meta.getBadgeText().isBlank()) {
			vo.setBadgeText(meta.getBadgeText());
			vo.setBadgeType(meta.getBadgeType() == null ? "soft" : meta.getBadgeType());
			return;
		}
		if (Boolean.TRUE.equals(vo.getPickupOnly())) {
			vo.setBadgeText(vo.getStoreName() + "自提");
			vo.setBadgeType("pickup");
			return;
		}
		if (Boolean.TRUE.equals(vo.getLoose())) {
			vo.setBadgeText("散称");
			vo.setBadgeType("soft");
			return;
		}
		if (vo.getMemberPrice() != null) {
			vo.setBadgeText("会员价");
			vo.setBadgeType("member");
		}
	}

	/* ---------------- 远程调用与缓存 ---------------- */

	public SkuDetailVO getSkuDetail(Long skuId) {
		if (skuId == null) {
			return null;
		}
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

	public List<SkuDetailVO> batchSkuDetail(List<Long> skuIds) {
		if (skuIds == null || skuIds.isEmpty()) {
			return List.of();
		}
		try {
			ApiResult<List<SkuDetailVO>> result = remoteArtService.batchSkuDetail(skuIds);
			if (result == null || !ApiResult.SUCCESS_CODE.equals(result.getCode()) || result.getData() == null) {
				return List.of();
			}
			return result.getData();
		}
		catch (RuntimeException e) {
			log.warn("调用 ART 批量商品详情失败", e);
			return List.of();
		}
	}

	public PriceCalcResultVO tryCalcPrice(Long skuId, Long storeId, long memberId) {
		try {
			ApiResult<PriceCalcResultVO> result = remoteArtService.calcPrice(skuId, storeId, BigDecimal.ONE,
					memberId > 0 ? memberId : null);
			if (result == null || !ApiResult.SUCCESS_CODE.equals(result.getCode())) {
				return null;
			}
			PriceCalcResultVO data = result.getData();
			if (data == null || Boolean.FALSE.equals(data.getSellable())) {
				return null;
			}
			return data;
		}
		catch (RuntimeException e) {
			log.debug("ART 计价不可售 skuId={} storeId={}：{}", skuId, storeId, e.getMessage());
			return null;
		}
	}

	public BigDecimal memberDiscountRate(long memberId) {
		if (memberId <= 0) {
			return null;
		}
		try {
			ApiResult<MemberSnapshotVO> result = remoteCrmService.snapshot(memberId);
			if (result == null || !ApiResult.SUCCESS_CODE.equals(result.getCode()) || result.getData() == null) {
				return null;
			}
			return result.getData().getDiscountRate();
		}
		catch (RuntimeException e) {
			log.warn("调用 CRM 会员快照失败 memberId={}", memberId, e);
			return null;
		}
	}

	public NearestBatchVO tryNearestBatch(Long skuId, Long storeId) {
		try {
			ApiResult<NearestBatchVO> result = remoteStkBatchService.nearestBatch(skuId, storeId);
			if (result == null || !ApiResult.SUCCESS_CODE.equals(result.getCode())) {
				return null;
			}
			return result.getData();
		}
		catch (RuntimeException e) {
			log.warn("调用 STK 最近批次失败 skuId={} storeId={}", skuId, storeId, e);
			return null;
		}
	}

	public Map<Long, BigDecimal> loadStoreSellable(Long storeId) {
		if (storeId == null) {
			return Map.of();
		}
		try {
			Specification<ChannelAlloc> spec = (root, query, cb) -> cb.equal(root.get("storeId"), storeId);
			return channelAllocRepository.findAll(spec).stream()
				.filter(alloc -> alloc.getSkuId() != null)
				.collect(Collectors.toMap(ChannelAlloc::getSkuId,
						alloc -> alloc.getSellableQty() == null ? ZERO : alloc.getSellableQty(), BigDecimal::add));
		}
		catch (RuntimeException e) {
			log.warn("加载门店渠道可售量失败 storeId={}", storeId, e);
			return Map.of();
		}
	}

	private Map<Long, OmpMallSkuMeta> loadMetas(List<Long> skuIds) {
		if (skuIds == null || skuIds.isEmpty()) {
			return Map.of();
		}
		return metaRepository.findAllById(skuIds).stream()
			.collect(Collectors.toMap(OmpMallSkuMeta::getSkuId, Function.identity(), (a, b) -> a));
	}

	private Map<Long, NearestBatchVO> loadBatches(List<Long> skuIds, Long storeId) {
		Map<Long, NearestBatchVO> map = new LinkedHashMap<>();
		for (Long skuId : skuIds) {
			NearestBatchVO batch = tryNearestBatch(skuId, storeId);
			if (batch != null) {
				map.put(skuId, batch);
			}
		}
		return map;
	}

	private List<CategoryBriefVO> listCategories() {
		try {
			ApiResult<List<CategoryBriefVO>> result = remoteArtService.listCategories();
			if (result == null || !ApiResult.SUCCESS_CODE.equals(result.getCode()) || result.getData() == null) {
				return List.of();
			}
			return result.getData();
		}
		catch (RuntimeException e) {
			log.warn("调用 ART 分类列表失败", e);
			return List.of();
		}
	}

	private List<SkuDetailVO> searchSkus(Long storeId, String keyword, Long categoryId, int pageNo, int pageSize) {
		try {
			ApiResult<PageResult<SkuDetailVO>> result = remoteArtService.searchSkus(storeId, keyword, categoryId,
					pageNo, pageSize);
			if (result == null || !ApiResult.SUCCESS_CODE.equals(result.getCode()) || result.getData() == null
					|| result.getData().getRecords() == null) {
				return List.of();
			}
			return result.getData().getRecords();
		}
		catch (RuntimeException e) {
			log.warn("调用 ART 可售商品检索失败 storeId={}", storeId, e);
			return List.of();
		}
	}

	private StoreMallBrief mallBrief(Long storeId) {
		try {
			ApiResult<StoreMallBrief> result = remoteStoreService.mallBrief(storeId);
			if (result == null || !ApiResult.SUCCESS_CODE.equals(result.getCode())) {
				return null;
			}
			return result.getData();
		}
		catch (RuntimeException e) {
			log.warn("调用 STORE 门店简报失败 storeId={}", storeId, e);
			return null;
		}
	}

	private List<StoreMallBrief> mallList() {
		try {
			ApiResult<List<StoreMallBrief>> result = remoteStoreService.mallList();
			if (result == null || !ApiResult.SUCCESS_CODE.equals(result.getCode()) || result.getData() == null) {
				return List.of();
			}
			return result.getData();
		}
		catch (RuntimeException e) {
			log.warn("调用 STORE 门店列表失败", e);
			return List.of();
		}
	}

	private MallStoreVO toStoreVO(StoreMallBrief brief) {
		MallStoreVO vo = new MallStoreVO();
		vo.setStoreId(brief.storeId());
		vo.setStoreName(brief.storeName());
		vo.setAddress(brief.address());
		vo.setBusinessHours(brief.businessHours());
		vo.setSupportsDelivery(Boolean.TRUE.equals(brief.supportsDelivery()));
		vo.setSupportsPickup(Boolean.TRUE.equals(brief.supportsPickup()));
		vo.setDistanceText(null);
		vo.setIsDefault(false);
		return vo;
	}

	/* ---------------- 小工具 ---------------- */

	private void copyCard(ProductCardVO src, ProductDetailVO dst) {
		dst.setSkuId(src.getSkuId());
		dst.setStoreId(src.getStoreId());
		dst.setStoreName(src.getStoreName());
		dst.setPickupOnly(src.getPickupOnly());
		dst.setName(src.getName());
		dst.setEn(src.getEn());
		dst.setIconKey(src.getIconKey());
		dst.setImageUrl(src.getImageUrl());
		dst.setCategoryId(src.getCategoryId());
		dst.setCategoryName(src.getCategoryName());
		dst.setSpec(src.getSpec());
		dst.setUnit(src.getUnit());
		dst.setLoose(src.getLoose());
		dst.setPinyin(src.getPinyin());
		dst.setGrade(src.getGrade());
		dst.setOrigin(src.getOrigin());
		dst.setDesc(src.getDesc());
		dst.setListPrice(src.getListPrice());
		dst.setDealPrice(src.getDealPrice());
		dst.setDealPriceType(src.getDealPriceType());
		dst.setNearExpiry(src.getNearExpiry());
		dst.setMemberPrice(src.getMemberPrice());
		dst.setBadgeText(src.getBadgeText());
		dst.setBadgeType(src.getBadgeType());
		dst.setBatchNo(src.getBatchNo());
		dst.setRemainingDays(src.getRemainingDays());
		dst.setSellableQty(src.getSellableQty());
		dst.setMeta(src.getMeta());
	}

	/**
	 * ART 价格方案类型（1-门店标价 2-会员价 3-活动价 4-临期折价）→ 顾客端优惠类型（0-无 1-会员价 2-活动价 5-临期折价）。
	 */
	public static int mapPriceType(Byte raw) {
		if (raw == null) {
			return 0;
		}
		return switch (raw.intValue()) {
			case 2 -> 1;
			case 3 -> 2;
			case 4 -> 5;
			default -> 0;
		};
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value;
	}

	static String formatZhe(BigDecimal rate) {
		BigDecimal zhe = rate.multiply(BigDecimal.TEN).setScale(1, RoundingMode.HALF_UP).stripTrailingZeros();
		return zhe.toPlainString();
	}

	static String fallbackSpec(String specJson, String saleUnit) {
		String first = null;
		if (specJson != null && !specJson.isBlank()) {
			String text = specJson.trim();
			if (text.startsWith("{") && text.contains(":")) {
				int idx = text.indexOf(':');
				String rest = text.substring(idx + 1).trim();
				if (rest.startsWith("\"")) {
					int end = rest.indexOf('"', 1);
					if (end > 1) {
						first = rest.substring(1, end);
					}
				}
				else {
					int end = rest.indexOf(',');
					first = end > 0 ? rest.substring(0, end).trim().replaceAll("[}]$", "").trim() : rest.replaceAll("[}]$", "").trim();
				}
			}
			else {
				first = text;
			}
		}
		if (first == null || first.isBlank()) {
			return saleUnit == null ? "" : saleUnit;
		}
		return saleUnit == null || saleUnit.isBlank() ? first : first + " · " + saleUnit;
	}

	static String deriveIconKey(String name) {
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