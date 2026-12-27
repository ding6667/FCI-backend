package com.fci.omp.service;

import com.fci.art.api.PriceCalcResultVO;
import com.fci.art.api.SkuDetailVO;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.omp.dto.mall.MallDtos.CartAddCmd;
import com.fci.omp.dto.mall.MallDtos.CartAddVO;
import com.fci.omp.dto.mall.MallDtos.CartItemVO;
import com.fci.omp.dto.mall.MallDtos.CartVO;
import com.fci.omp.dto.mall.MallDtos.MallStoreVO;
import com.fci.omp.dto.mall.MallDtos.ProductCardVO;
import com.fci.omp.entity.OmpMallSkuMeta;
import com.fci.omp.repository.OmpMallSkuMetaRepository;
import com.fci.stk.api.NearestBatchVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 顾客端购物袋（O4–O7）：按门店购物车分组，同 SKU 累加，标品上限 9 件，散称固定 1kg（不变更数量）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MallCartService {

	private static final BigDecimal MAX_QTY = new BigDecimal("9");

	private final JdbcTemplate jdbcTemplate;

	private final MallCatalogService catalogService;

	private final OmpMallSkuMetaRepository metaRepository;

	/* ---------------- O4 查询购物袋 ---------------- */

	@Transactional(rollbackFor = Exception.class)
	public CartVO cart(long memberId) {
		List<Map<String, Object>> rows = jdbcTemplate.queryForList(
				"SELECT c.id AS cart_id, c.store_id, i.id AS item_id, i.sku_id, i.qty FROM omp_cart c "
						+ "JOIN omp_cart_item i ON i.cart_id = c.id WHERE c.member_id = ? "
						+ "ORDER BY c.store_id ASC, i.id ASC",
				memberId);
		CartVO vo = new CartVO();
		List<CartItemVO> items = new ArrayList<>();
		int invalid = 0;
		vo.setItems(items);
		vo.setInvalidCount(0);
		if (rows.isEmpty()) {
			return vo;
		}
		List<Long> skuIds = rows.stream().map(r -> asLong(r.get("sku_id"))).filter(java.util.Objects::nonNull)
			.distinct().toList();
		Map<Long, SkuDetailVO> skuMap = catalogService.batchSkuDetail(skuIds).stream()
			.collect(Collectors.toMap(SkuDetailVO::getSkuId, Function.identity(), (a, b) -> a));
		Map<Long, OmpMallSkuMeta> metaMap = metaRepository.findAllById(skuIds).stream()
			.collect(Collectors.toMap(OmpMallSkuMeta::getSkuId, Function.identity(), (a, b) -> a));
		BigDecimal discountRate = catalogService.memberDiscountRate(memberId);

		Map<Long, MallStoreVO> storeCache = new HashMap<>();
		Map<Long, Map<Long, BigDecimal>> sellableCache = new HashMap<>();
		Map<Long, PriceCalcResultVO> priceCache = new HashMap<>();
		Map<Long, NearestBatchVO> batchCache = new HashMap<>();

		for (Map<String, Object> row : rows) {
			Long itemId = asLong(row.get("item_id"));
			Long skuId = asLong(row.get("sku_id"));
			Long storeId = asLong(row.get("store_id"));
			BigDecimal qty = asDecimal(row.get("qty"));
			SkuDetailVO sku = skuMap.get(skuId);
			MallStoreVO store = storeCache.computeIfAbsent(storeId, id -> {
				try {
					return catalogService.storeBrief(id);
				}
				catch (RuntimeException e) {
					return null;
				}
			});
			ProductCardVO card = null;
			if (sku != null && store != null) {
				Map<Long, BigDecimal> sellable = sellableCache.computeIfAbsent(storeId,
						id -> catalogService.loadStoreSellable(id));
				PriceCalcResultVO price = priceCache.computeIfAbsent(skuId,
						id -> catalogService.tryCalcPrice(id, storeId, memberId));
				NearestBatchVO batch = batchCache.computeIfAbsent(skuId, id -> catalogService.tryNearestBatch(id, storeId));
				card = catalogService.assemble(sku, store, sellable.getOrDefault(skuId, BigDecimal.ZERO), batch,
						metaMap.get(skuId), discountRate, price);
			}
			if (card == null || card.getSellableQty() == null || card.getSellableQty().signum() <= 0) {
				jdbcTemplate.update("DELETE FROM omp_cart_item WHERE id = ?", itemId);
				invalid++;
				continue;
			}
			CartItemVO item = new CartItemVO();
			item.setItemId(itemId);
			item.setQty(qty);
			item.setSku(card);
			items.add(item);
		}
		vo.setInvalidCount(invalid);
		return vo;
	}

	/* ---------------- O5 加入购物袋 ---------------- */

	@Transactional(rollbackFor = Exception.class)
	public CartAddVO add(long memberId, CartAddCmd cmd) {
		if (cmd == null || cmd.getStoreId() == null || cmd.getSkuId() == null) {
			throw new BizException(ErrorCode.COMMON_400, "storeId / skuId 不能为空");
		}
		BigDecimal qty = cmd.getQty() == null ? BigDecimal.ONE : cmd.getQty();
		if (qty.signum() <= 0) {
			throw new BizException(ErrorCode.COMMON_400, "数量必须大于 0");
		}
		Long storeId = cmd.getStoreId();
		Long skuId = cmd.getSkuId();
		SkuDetailVO sku = catalogService.getSkuDetail(skuId);
		String name = sku == null || sku.getProductName() == null ? "商品" : sku.getProductName();
		if (sku == null) {
			throw new BizException("ORD_001", "「" + name + "」已下架，请移除");
		}
		PriceCalcResultVO price = catalogService.tryCalcPrice(skuId, storeId, memberId);
		if (price == null) {
			throw new BizException("ORD_001", "「" + name + "」已下架，请移除");
		}
		BigDecimal sellable = catalogService.loadStoreSellable(storeId).getOrDefault(skuId, BigDecimal.ZERO);
		if (sellable.signum() <= 0) {
			throw new BizException("ORD_002", "「" + name + "」库存不足，请调整数量");
		}
		boolean loose = sku.getWeighType() != null && sku.getWeighType() == 1;

		Long cartId = findCartId(memberId, storeId);
		if (cartId == null) {
			jdbcTemplate.update("INSERT INTO omp_cart(member_id, store_id, create_time, update_time) VALUES(?,?,?,?)",
					memberId, storeId, LocalDateTime.now(), LocalDateTime.now());
			cartId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
		}
		List<Map<String, Object>> existing = jdbcTemplate.queryForList(
				"SELECT id, qty FROM omp_cart_item WHERE cart_id = ? AND sku_id = ? LIMIT 1", cartId, skuId);

		CartAddVO vo = new CartAddVO();
		vo.setSkuId(skuId);
		if (loose) {
			// 散称：固定 1.0kg 预估，已存在不累加
			if (existing.isEmpty()) {
				jdbcTemplate.update("INSERT INTO omp_cart_item(cart_id, sku_id, qty, unit_price, create_time, update_time) "
						+ "VALUES(?,?,?,?,?,?)", cartId, skuId, BigDecimal.ONE.setScale(3, RoundingMode.HALF_UP),
						sku.getPrice(), LocalDateTime.now(), LocalDateTime.now());
				vo.setItemId(jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class));
				vo.setQty(BigDecimal.ONE);
				vo.setCreated(true);
				vo.setCapped(false);
			}
			else {
				vo.setItemId(asLong(existing.get(0).get("id")));
				vo.setQty(asDecimal(existing.get(0).get("qty")));
				vo.setCreated(false);
				vo.setCapped(true);
			}
			return vo;
		}

		BigDecimal target;
		boolean created;
		boolean capped;
		if (existing.isEmpty()) {
			created = true;
			capped = qty.compareTo(MAX_QTY) > 0;
			target = qty.min(MAX_QTY);
		}
		else {
			created = false;
			BigDecimal old = asDecimal(existing.get(0).get("qty"));
			BigDecimal sum = old.add(qty);
			capped = sum.compareTo(MAX_QTY) > 0;
			target = sum.min(MAX_QTY);
		}
		if (target.compareTo(sellable) > 0) {
			throw new BizException("ORD_002", "「" + name + "」库存不足，请调整数量");
		}
		if (existing.isEmpty()) {
			jdbcTemplate.update("INSERT INTO omp_cart_item(cart_id, sku_id, qty, unit_price, create_time, update_time) "
					+ "VALUES(?,?,?,?,?,?)", cartId, skuId, target, sku.getPrice(), LocalDateTime.now(),
					LocalDateTime.now());
			vo.setItemId(jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class));
		}
		else {
			Long itemId = asLong(existing.get(0).get("id"));
			jdbcTemplate.update("UPDATE omp_cart_item SET qty = ?, update_time = ? WHERE id = ?", target,
					LocalDateTime.now(), itemId);
			vo.setItemId(itemId);
		}
		vo.setQty(target);
		vo.setCreated(created);
		vo.setCapped(capped);
		return vo;
	}

	/* ---------------- O6 修改数量 ---------------- */

	@Transactional(rollbackFor = Exception.class)
	public void updateQty(long memberId, Long itemId, BigDecimal qty) {
		Map<String, Object> row = requireItem(memberId, itemId);
		Long skuId = asLong(row.get("sku_id"));
		Long storeId = asLong(row.get("store_id"));
		SkuDetailVO sku = catalogService.getSkuDetail(skuId);
		if (sku == null) {
			throw new BizException("CART_001", "购物袋商品不存在或已移除");
		}
		boolean loose = sku.getWeighType() != null && sku.getWeighType() == 1;
		if (loose) {
			throw new BizException("CART_002", "散称商品需重新称重，请删除后重加");
		}
		if (qty == null || qty.compareTo(BigDecimal.ONE) < 0 || qty.compareTo(MAX_QTY) > 0
				|| qty.stripTrailingZeros().scale() > 0) {
			throw new BizException("CART_003", "商品数量需在 1–9 件之间");
		}
		BigDecimal sellable = catalogService.loadStoreSellable(storeId).getOrDefault(skuId, BigDecimal.ZERO);
		if (qty.compareTo(sellable) > 0) {
			String name = sku.getProductName() == null ? "商品" : sku.getProductName();
			throw new BizException("ORD_002", "「" + name + "」库存不足，请调整数量");
		}
		jdbcTemplate.update("UPDATE omp_cart_item SET qty = ?, update_time = ? WHERE id = ?", qty, LocalDateTime.now(),
				itemId);
	}

	/* ---------------- O7 删除条目 ---------------- */

	@Transactional(rollbackFor = Exception.class)
	public void remove(long memberId, Long itemId) {
		if (itemId == null) {
			return;
		}
		jdbcTemplate.update("DELETE i FROM omp_cart_item i JOIN omp_cart c ON c.id = i.cart_id "
				+ "WHERE i.id = ? AND c.member_id = ?", itemId, memberId);
	}

	private Map<String, Object> requireItem(long memberId, Long itemId) {
		if (itemId == null) {
			throw new BizException("CART_001", "购物袋商品不存在或已移除");
		}
		List<Map<String, Object>> rows = jdbcTemplate.queryForList(
				"SELECT i.id, i.sku_id, c.store_id, c.member_id FROM omp_cart_item i "
						+ "JOIN omp_cart c ON c.id = i.cart_id WHERE i.id = ? LIMIT 1",
				itemId);
		if (rows.isEmpty() || asLong(rows.get(0).get("member_id")) == null
				|| asLong(rows.get(0).get("member_id")) != memberId) {
			throw new BizException("CART_001", "购物袋商品不存在或已移除");
		}
		return rows.get(0);
	}

	private Long findCartId(long memberId, Long storeId) {
		List<Map<String, Object>> carts = jdbcTemplate.queryForList(
				"SELECT id FROM omp_cart WHERE member_id = ? AND store_id = ? ORDER BY id LIMIT 1", memberId, storeId);
		return carts.isEmpty() ? null : asLong(carts.get(0).get("id"));
	}

	private static Long asLong(Object o) {
		if (o == null) {
			return null;
		}
		return o instanceof Number n ? n.longValue() : Long.valueOf(String.valueOf(o));
	}

	private static BigDecimal asDecimal(Object o) {
		if (o == null) {
			return BigDecimal.ZERO;
		}
		return o instanceof BigDecimal b ? b : new BigDecimal(String.valueOf(o));
	}
}