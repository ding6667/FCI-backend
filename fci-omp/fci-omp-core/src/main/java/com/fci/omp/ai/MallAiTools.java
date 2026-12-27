package com.fci.omp.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fci.common.api.ApiResult;
import com.fci.crm.api.RemoteCrmService;
import com.fci.crm.dto.MallDtos.CouponOptionVO;
import com.fci.crm.dto.MallDtos.MemberCouponBriefVO;
import com.fci.crm.dto.MallDtos.MemberWalletVO;
import com.fci.oms.api.RemoteOrderService;
import com.fci.omp.dto.mall.MallDtos.CartItemVO;
import com.fci.omp.dto.mall.MallDtos.CartVO;
import com.fci.omp.dto.mall.MallDtos.FreshBriefVO;
import com.fci.omp.dto.mall.MallDtos.MallHomeVO;
import com.fci.omp.dto.mall.MallDtos.MallStoreVO;
import com.fci.omp.dto.mall.MallDtos.ProductCardVO;
import com.fci.omp.dto.mall.MallDtos.ProductMetaVO;
import com.fci.omp.service.MallCartService;
import com.fci.omp.service.MallCatalogService;
import com.fci.stk.api.RemoteStkBatchService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * 问果 AI 的只读工具集（每次对话按会员实例化一个）。
 *
 * <p><b>只读契约：</b>本类只做查询/计算，不包含任何写入、修改、加购、下单、领券、改地址方法。
 * 「推荐商品列表 + 加入购物袋」由 {@link #recommendProducts} 产出结构化 ui 载荷，经 SSE {@code ui} 事件下发前端，
 * 由前端解包渲染推荐卡并在用户点击时自行调用购物车接口，模型只负责读数据与组织回答。</p>
 */
@Slf4j
public class MallAiTools {

	private static final BigDecimal HALF = new BigDecimal("0.5");

	private static final BigDecimal ZERO = BigDecimal.ZERO;

	private final long memberId;

	private final Long storeId;

	private final MallCatalogService catalog;

	private final MallCartService cartService;

	private final RemoteCrmService crmRemote;

	private final RemoteOrderService omsRemote;

	private final RemoteStkBatchService stkRemote;

	private final ObjectMapper objectMapper;

	private final Consumer<Map<String, Object>> uiSink;

	private final OmpAiProperties props;

	private MallHomeVO homeCache;

	private boolean homeLoaded;

	public MallAiTools(long memberId, Long storeId, MallCatalogService catalog, MallCartService cartService,
			RemoteCrmService crmRemote, RemoteOrderService omsRemote, RemoteStkBatchService stkRemote,
			ObjectMapper objectMapper, Consumer<Map<String, Object>> uiSink, OmpAiProperties props) {
		this.memberId = memberId;
		this.storeId = storeId;
		this.catalog = catalog;
		this.cartService = cartService;
		this.crmRemote = crmRemote;
		this.omsRemote = omsRemote;
		this.stkRemote = stkRemote;
		this.objectMapper = objectMapper;
		this.uiSink = uiSink;
		this.props = props;
	}

	/* ==================== 1. 推荐商品（带 ui 载荷下发前端渲染推荐卡） ==================== */

	@Tool(name = "recommendProducts", description = "【推荐类问题必须先调用本工具，禁止凭常识直接列水果】按场景给当前顾客推荐门店在售鲜果，并会自动把推荐结果渲染成顾客端界面上的“可加购推荐卡片”。"
			+ "mode 可选值：vc=补维C/免疫力/口腔溃疡，new=今日新到，season=当季必吃，gift=送礼，value=便宜划算/日常口粮，weather=天气补水/解渴，hot=热销/随便看看；"
			+ "要找某个具体商品（如“有草莓吗”“脐橙”）时把商品名放到 keyword 参数（此时忽略 mode）。"
			+ "顾客问“缺维C吃什么/今天吃什么/有什么推荐/新到了什么/当季吃什么/送人怎么挑/便宜的/天气干吃什么/找某商品”时都必须调用本工具，再根据返回的真实商品数据组织回答，回答里只能提返回结果中的商品。")
	public String recommendProducts(
			@ToolParam(required = false, description = "推荐场景：vc/new/season/gift/value/weather/hot，留空等同 hot") String mode,
			@ToolParam(required = false, description = "商品关键词（商品名/品类/拼音/产地），用于找具体商品") String keyword,
			@ToolParam(required = false, description = "最多返回几款，默认按场景 2–4 款，最大 6") Integer limit) {
		try {
			MallHomeVO home = home();
			List<ProductCardVO> pool = home == null || home.getProducts() == null ? List.of() : home.getProducts();
			String kw = StringUtils.hasText(keyword) ? keyword.trim() : null;
			String m = normalizeMode(mode);
			int max = limit == null ? defaultLimit(m, kw != null) : limit;
			max = Math.max(1, Math.min(max, Math.max(1, props.getMaxRecoItems())));

			List<ProductCardVO> picked;
			String uiMode;
			if (kw != null) {
				picked = findByKeyword(kw, max);
				uiMode = "tag";
			}
			else {
				picked = pickByMode(pool, m, max);
				uiMode = switch (m) {
					case "vc" -> "vc";
					case "new" -> "new";
					case "season" -> "season";
					default -> "tag";
				};
			}
			if (picked.isEmpty()) {
				Map<String, Object> empty = new LinkedHashMap<>();
				empty.put("ok", false);
				empty.put("count", 0);
				empty.put("message", kw != null ? "门店当前没有找到与「" + kw + "」相关的在售商品" : "门店当前没有符合条件的在售商品");
				return json(empty);
			}
			List<Map<String, Object>> uiItems = new ArrayList<>();
			List<Map<String, Object>> items = new ArrayList<>();
			List<Long> skuIds = new ArrayList<>();
			for (ProductCardVO p : picked) {
				skuIds.add(p.getSkuId());
				Map<String, Object> ui = new LinkedHashMap<>();
				ui.put("skuId", p.getSkuId());
				ui.put("name", p.getName());
				ui.put("iconKey", p.getIconKey());
				ui.put("imageUrl", p.getImageUrl());
				ui.put("price", nvl(p.getListPrice()));
				ui.put("unit", p.getUnit());
				ui.put("spec", p.getSpec());
				ui.put("why", whyOf(p));
				ui.put("badge", badgeOf(p, uiMode));
				ui.put("storeId", p.getStoreId());
				ui.put("pickupOnly", p.getPickupOnly());
				ui.put("categoryName", p.getCategoryName());
				ui.put("aiTag", p.getMeta() == null ? null : p.getMeta().getAiTag());
				ui.put("vcMg", p.getMeta() == null ? null : p.getMeta().getVcMg());
				ui.put("arriveTime", p.getMeta() == null ? null : p.getMeta().getArriveTime());
				uiItems.add(ui);
				items.add(cardLite(p));
			}
			Map<String, Object> uiPayload = new LinkedHashMap<>();
			uiPayload.put("type", "reco");
			uiPayload.put("mode", uiMode);
			uiPayload.put("skuIds", skuIds);
			uiPayload.put("items", uiItems);
			emitUi(uiPayload);

			Map<String, Object> out = new LinkedHashMap<>();
			out.put("ok", true);
			out.put("mode", uiMode);
			out.put("renderer", "reco_cards");
			out.put("count", picked.size());
			out.put("items", items);
			out.put("hint", "推荐卡片已自动展示在顾客界面（可点 + 或一键加入购物袋），回答里不用逐项列参数，简短说清为什么推荐即可；加购要引导顾客点卡片上的按钮。");
			return json(out);
		}
		catch (RuntimeException e) {
			log.warn("AI 工具 recommendProducts 失败 memberId={}: {}", memberId, e.toString());
			return fail("推荐商品暂时查不到，请稍后再试");
		}
	}

	/* ==================== 2. 查询商品（价格/库存/批次/效期） ==================== */

	@Tool(name = "queryProducts", description = "查询门店在售商品明细：原价、成交价（会员价/活动价/临期特价）、可售库存、规格单位、产地、批次号、是否临期与剩余效期天数、AI 标签。"
			+ "用户问某商品“有没有/多少钱/还有货吗/是新到的吗/批次是多少/哪个更便宜”时调用。")
	public String queryProducts(
			@ToolParam(required = false, description = "商品关键词（商品名/品类/拼音/产地）；留空返回门店默认排序的前几款") String keyword,
			@ToolParam(required = false, description = "最多返回几条，默认 5，最大 10") Integer limit) {
		try {
			int max = Math.max(1, Math.min(limit == null ? 5 : limit, 10));
			String kw = StringUtils.hasText(keyword) ? keyword.trim() : null;
			List<ProductCardVO> found = kw == null ? firstProducts(home(), max) : findByKeyword(kw, max);
			if (found.isEmpty()) {
				Map<String, Object> out = new LinkedHashMap<>();
				out.put("ok", false);
				out.put("found", 0);
				out.put("message", kw == null ? "门店当前没有在售商品" : "门店没有找到与「" + kw + "」相关的在售商品");
				return json(out);
			}
			List<Map<String, Object>> items = new ArrayList<>();
			for (ProductCardVO p : found) {
				items.add(cardLite(p));
			}
			Map<String, Object> out = new LinkedHashMap<>();
			out.put("ok", true);
			out.put("keyword", kw);
			out.put("found", items.size());
			out.put("items", items);
			return json(out);
		}
		catch (RuntimeException e) {
			log.warn("AI 工具 queryProducts 失败 memberId={}: {}", memberId, e.toString());
			return fail("商品信息暂时查不到，请稍后再试");
		}
	}

	/* ==================== 3. 会员资产（积分/等级/成长值/券数） ==================== */

	@Tool(name = "getMemberWallet", description = "查询当前顾客自己的会员资产：会员等级与折扣、当前积分、累计积分、成长值、离下一等级还差多少成长值、可用优惠券张数。"
			+ "用户问“我有多少积分/我是什么会员/打几折/还差多少升级/我有几张券”时调用。")
	public String getMemberWallet() {
		try {
			ApiResult<MemberWalletVO> res = crmRemote.memberWallet(memberId);
			if (res == null || !ApiResult.SUCCESS_CODE.equals(res.getCode()) || res.getData() == null) {
				return fail("会员资产暂时查不到，请稍后再试");
			}
			MemberWalletVO w = res.getData();
			Map<String, Object> out = new LinkedHashMap<>();
			out.put("ok", true);
			out.put("nickname", w.getNickname());
			out.put("levelName", w.getLevelName());
			out.put("levelCode", w.getLevelCode());
			out.put("discountRate", nvl(w.getDiscountRate()));
			out.put("discountText", discountText(w.getDiscountRate()));
			out.put("pointsRate", nvl(w.getPointsRate()));
			out.put("pointsRateText", "每消费 1 元积 " + (w.getPointsRate() == null ? "1" : w.getPointsRate().stripTrailingZeros().toPlainString()) + " 分");
			out.put("pointsBalance", w.getPointsBalance() == null ? 0 : w.getPointsBalance());
			out.put("pointsTotal", w.getPointsTotal() == null ? 0 : w.getPointsTotal());
			out.put("growthValue", w.getGrowthValue() == null ? 0 : w.getGrowthValue());
			out.put("nextLevelName", w.getNextLevelName());
			out.put("growthToNext", w.getGrowthToNext() == null ? 0 : w.getGrowthToNext());
			out.put("usableCouponCount", w.getUsableCouponCount() == null ? 0 : w.getUsableCouponCount());
			out.put("note", w.getNextLevelName() == null ? "已是最高等级"
					: "再攒 " + (w.getGrowthToNext() == null ? 0 : w.getGrowthToNext()) + " 成长值可升级为 " + w.getNextLevelName());
			return json(out);
		}
		catch (RuntimeException e) {
			log.warn("AI 工具 getMemberWallet 失败 memberId={}: {}", memberId, e.toString());
			return fail("会员资产暂时查不到，请稍后再试");
		}
	}

	/* ==================== 4. 券包列表 ==================== */

	@Tool(name = "listMyCoupons", description = "查询当前顾客的券包：每张券的名称、满减面额或折扣率、使用门槛、适用范围、有效期、状态（未使用/已使用/已过期）。"
			+ "用户问“我有哪些券/我的券什么时候过期/券包里有什么”时调用；问“怎么用券/某单能用哪张”请改用 adviseCoupons。")
	public String listMyCoupons(
			@ToolParam(required = false, description = "筛选状态：0=未使用，1=已使用，2=已过期；不传返回全部") Integer status) {
		try {
			ApiResult<List<MemberCouponBriefVO>> res = crmRemote.memberCoupons(memberId, status);
			if (res == null || !ApiResult.SUCCESS_CODE.equals(res.getCode()) || res.getData() == null) {
				return fail("券包暂时查不到，请稍后再试");
			}
			List<Map<String, Object>> list = new ArrayList<>();
			for (MemberCouponBriefVO c : res.getData()) {
				Map<String, Object> m = new LinkedHashMap<>();
				m.put("couponName", c.getCouponName());
				m.put("typeText", couponTypeText(c.getCouponType()));
				m.put("faceText", couponFaceText(c));
				m.put("thresholdAmount", nvl(c.getThresholdAmount()));
				m.put("scopeText", c.getScopeText());
				m.put("validToText", c.getValidToText());
				m.put("statusText", c.getStatusText());
				m.put("restrictionText", c.getRestrictionText());
				list.add(m);
			}
			Map<String, Object> out = new LinkedHashMap<>();
			out.put("ok", true);
			out.put("count", list.size());
			out.put("coupons", list);
			out.put("note", list.isEmpty() ? "券包里暂时没有符合条件的优惠券" : "有效期与可用范围以结算页为准");
			return json(out);
		}
		catch (RuntimeException e) {
			log.warn("AI 工具 listMyCoupons 失败 memberId={}: {}", memberId, e.toString());
			return fail("券包暂时查不到，请稍后再试");
		}
	}

	/* ==================== 5. 优惠券试算与搭配建议 ==================== */

	@Tool(name = "adviseCoupons", description = "按当前购物袋金额（或用户指定的订单金额）试算优惠券：逐张说明可用/不可用及原因（如未达门槛还差多少）、每张能省多少钱，并给出最省钱的用券/凑单建议。"
			+ "用户问“怎么搭配优惠券/用哪张券最划算/有什么券能用/还差多少满减”时调用。")
	public String adviseCoupons(
			@ToolParam(required = false, description = "用户指定的订单金额（元）；不传则按当前购物袋的会员折后金额试算") Double orderAmount) {
		try {
			BigDecimal base;
			boolean promoApplied;
			String basis;
			if (orderAmount != null && orderAmount > 0) {
				base = round2(BigDecimal.valueOf(orderAmount));
				promoApplied = false;
				basis = "userAmount";
			}
			else {
				Map<String, Object> sum = summarizeCart();
				if (Boolean.TRUE.equals(sum.get("empty"))) {
					Map<String, Object> out = new LinkedHashMap<>();
					out.put("ok", false);
					out.put("empty", true);
					out.put("message", "购物袋是空的，没法按购物袋金额试算；可以告诉用户先加购，或请用户直接说一个订单金额。");
					return json(out);
				}
				base = (BigDecimal) sum.get("afterMember");
				promoApplied = Boolean.TRUE.equals(sum.get("promoApplied"));
				basis = "cart";
			}
			ApiResult<List<CouponOptionVO>> res = crmRemote.couponOptions(memberId, base, promoApplied, storeId, "MINI");
			List<CouponOptionVO> options = res == null || !ApiResult.SUCCESS_CODE.equals(res.getCode()) || res.getData() == null
					? List.of() : res.getData();

			List<Map<String, Object>> usableList = new ArrayList<>();
			List<Map<String, Object>> unusableList = new ArrayList<>();
			List<Map<String, Object>> gapList = new ArrayList<>();
			for (CouponOptionVO o : options) {
				Map<String, Object> m = new LinkedHashMap<>();
				m.put("couponName", o.getCouponName());
				m.put("typeText", couponTypeText(o.getCouponType()));
				m.put("faceText", couponFaceText(o.getCouponType(), o.getDiscountAmount(), o.getDiscountRate(), o.getThresholdAmount()));
				m.put("thresholdAmount", nvl(o.getThresholdAmount()));
				m.put("scopeText", o.getScopeText());
				m.put("validToText", o.getValidToText());
				if (Boolean.TRUE.equals(o.getUsable())) {
					BigDecimal save = estimateCouponSave(o, base);
					m.put("usable", true);
					m.put("save", save);
					usableList.add(m);
				}
				else {
					m.put("usable", false);
					m.put("reason", o.getReason());
					unusableList.add(m);
					BigDecimal threshold = nvl(o.getThresholdAmount());
					if (o.getCouponType() != null && o.getCouponType() == 1 && threshold.compareTo(base) > 0) {
						BigDecimal gap = round2(threshold.subtract(base));
						Map<String, Object> g = new LinkedHashMap<>();
						g.put("couponName", o.getCouponName());
						g.put("gap", gap);
						g.put("faceText", couponFaceText(o.getCouponType(), o.getDiscountAmount(), o.getDiscountRate(), threshold));
						gapList.add(g);
					}
				}
			}
			usableList.sort((a, b) -> ((BigDecimal) b.get("save")).compareTo((BigDecimal) a.get("save")));
			gapList.sort(Comparator.comparing((Map<String, Object> g) -> (BigDecimal) g.get("gap")));

			List<String> advice = new ArrayList<>();
			Map<String, Object> best = null;
			if (!usableList.isEmpty()) {
				best = usableList.get(0);
				BigDecimal save = (BigDecimal) best.get("save");
				advice.add("最省用「" + best.get("couponName") + "」，可减 ¥" + money(save)
						+ (basis.equals("cart") ? "，预估到手 ¥" + money(round2(base.subtract(save))).replace(".00", "") : ""));
				if (usableList.size() > 1) {
					Map<String, Object> second = usableList.get(1);
					advice.add("次优是「" + second.get("couponName") + "」（减 ¥" + money((BigDecimal) second.get("save")) + "），同一单只能用一张，优先选省得多的");
				}
			}
			else if (!unusableList.isEmpty()) {
				advice.add("当前金额下没有可直接使用的券");
			}
			else {
				advice.add("当前没有可用的优惠券");
			}
			if (!gapList.isEmpty()) {
				Map<String, Object> g = gapList.get(0);
				BigDecimal gap = (BigDecimal) g.get("gap");
				advice.add("凑单提示：还差 ¥" + money(gap) + " 可用「" + g.get("couponName") + "」" + g.get("faceText")
						+ (gap.compareTo(new BigDecimal("30")) <= 0 ? "，可以顺手加一份当季水果" : "，差距较大不建议硬凑"));
			}
			if (promoApplied) {
				advice.add("购物袋含会员价/活动价/临期特价商品，部分满减券与特价同享规则见各券限制");
			}

			Map<String, Object> out = new LinkedHashMap<>();
			out.put("ok", true);
			out.put("basis", basis);
			out.put("orderAmount", base);
			out.put("promoApplied", promoApplied);
			out.put("bestCoupon", best);
			out.put("usable", usableList);
			out.put("unusable", unusableList);
			out.put("thresholdGaps", gapList);
			out.put("advice", advice);
			out.put("note", "金额为试算，优惠以结算页实时计算为准");
			return json(out);
		}
		catch (RuntimeException e) {
			log.warn("AI 工具 adviseCoupons 失败 memberId={}: {}", memberId, e.toString());
			return fail("优惠券试算暂时失败，请稍后再试");
		}
	}

	/* ==================== 6. 购物袋划算分析 ==================== */

	@Tool(name = "analyzeMyCart", description = "分析当前顾客购物袋买得划不划算：逐件列出原价、成交价、会员价/临期特价各省多少；汇总原价、会员优惠、临期/活动让利、折后金额、可用券与预估到手价；提示临期、失效商品、拆单、凑单建议。"
			+ "用户问“我购物车买得划算吗/帮我看看购物袋/一共多少钱/有没有更省的搭配”时调用。")
	public String analyzeMyCart() {
		try {
			Map<String, Object> sum = summarizeCart();
			if (Boolean.TRUE.equals(sum.get("empty"))) {
				Map<String, Object> out = new LinkedHashMap<>();
				out.put("ok", true);
				out.put("empty", true);
				out.put("message", "购物袋是空的，还没加购任何商品");
				return json(out);
			}
			BigDecimal subtotal = (BigDecimal) sum.get("subtotal");
			BigDecimal memberSaving = (BigDecimal) sum.get("memberSaving");
			BigDecimal promoSaving = (BigDecimal) sum.get("promoSaving");
			BigDecimal afterMember = (BigDecimal) sum.get("afterMember");
			boolean promoApplied = Boolean.TRUE.equals(sum.get("promoApplied"));

			List<String> advice = new ArrayList<>();
			Map<String, Object> couponOut = new LinkedHashMap<>();
			BigDecimal bestSave = ZERO;
			String bestName = null;
			try {
				ApiResult<List<CouponOptionVO>> res = crmRemote.couponOptions(memberId, afterMember, promoApplied, storeId, "MINI");
				List<CouponOptionVO> options = res == null || !ApiResult.SUCCESS_CODE.equals(res.getCode()) || res.getData() == null
						? List.of() : res.getData();
				List<Map<String, Object>> usable = new ArrayList<>();
				Map<String, Object> nearestGap = null;
				for (CouponOptionVO o : options) {
					if (Boolean.TRUE.equals(o.getUsable())) {
						BigDecimal save = estimateCouponSave(o, afterMember);
						Map<String, Object> m = new LinkedHashMap<>();
						m.put("couponName", o.getCouponName());
						m.put("save", save);
						usable.add(m);
						if (save.compareTo(bestSave) > 0) {
							bestSave = save;
							bestName = o.getCouponName();
						}
					}
					else if (o.getCouponType() != null && o.getCouponType() == 1
							&& nvl(o.getThresholdAmount()).compareTo(afterMember) > 0) {
						BigDecimal gap = round2(nvl(o.getThresholdAmount()).subtract(afterMember));
						if (nearestGap == null || gap.compareTo((BigDecimal) nearestGap.get("gap")) < 0) {
							nearestGap = new LinkedHashMap<>();
							nearestGap.put("couponName", o.getCouponName());
							nearestGap.put("gap", gap);
						}
					}
				}
				usable.sort((a, b) -> ((BigDecimal) b.get("save")).compareTo((BigDecimal) a.get("save")));
				couponOut.put("usableCount", usable.size());
				couponOut.put("usable", usable);
				if (nearestGap != null) {
					couponOut.put("nearestGap", nearestGap);
				}
			}
			catch (RuntimeException e) {
				log.warn("AI 工具 analyzeMyCart 查券失败 memberId={}: {}", memberId, e.toString());
				couponOut.put("error", "券试算暂时不可用");
			}

			BigDecimal totalSaved = round2(memberSaving.add(promoSaving).add(bestSave));
			BigDecimal estimatePay = round2(afterMember.subtract(bestSave).max(ZERO));

			// 结论与建议
			BigDecimal saveRatio = subtotal.signum() > 0
					? totalSaved.divide(subtotal, 4, RoundingMode.HALF_UP) : ZERO;
			String verdict;
			if (afterMember.signum() <= 0) {
				verdict = "金额计算异常，请以结算页为准";
			}
			else if (saveRatio.compareTo(new BigDecimal("0.15")) >= 0) {
				verdict = "挺划算：整体约 " + discountText(BigDecimal.ONE.subtract(saveRatio)) + "折，共省 ¥" + money(totalSaved);
			}
			else if (saveRatio.compareTo(new BigDecimal("0.05")) >= 0) {
				verdict = "价格正常偏实惠：共省 ¥" + money(totalSaved);
			}
			else {
				verdict = "基本是原价：共省 ¥" + money(totalSaved) + "，可看看有没有券或会员价商品";
			}
			advice.add(verdict);
			if (memberSaving.signum() > 0) {
				advice.add("会员价已帮你省 ¥" + money(memberSaving));
			}
			if (promoSaving.signum() > 0) {
				advice.add("临期/活动特价已让利 ¥" + money(promoSaving) + "，临期商品请按赏味期尽快吃完");
			}
			if (bestName != null) {
				advice.add("结算时选「" + bestName + "」还能再减 ¥" + money(bestSave) + "，预估到手 ¥" + money(estimatePay));
			}
			if (couponOut.get("nearestGap") instanceof Map<?, ?> gapMap) {
				BigDecimal gap = (BigDecimal) gapMap.get("gap");
				advice.add("还差 ¥" + money(gap) + " 可用「" + gapMap.get("couponName") + "」"
						+ (gap.compareTo(new BigDecimal("20")) <= 0 ? "，小凑一单更划算" : "，不建议硬凑"));
			}
			int storeCount = ((Number) sum.get("storeCount")).intValue();
			if (storeCount > 1) {
				advice.add("购物袋分布在 " + storeCount + " 家门店，结算会自动拆成 " + storeCount + " 个订单");
			}
			int invalidCount = ((Number) sum.get("invalidCount")).intValue();
			if (invalidCount > 0) {
				advice.add("有 " + invalidCount + " 件失效商品不参与计算，建议去购物袋清理");
			}

			Map<String, Object> out = new LinkedHashMap<>();
			out.put("ok", true);
			out.put("empty", false);
			out.put("itemCount", sum.get("itemCount"));
			out.put("storeCount", storeCount);
			out.put("invalidCount", invalidCount);
			out.put("totals", totalsMap(subtotal, memberSaving, promoSaving, afterMember));
			out.put("afterCouponEstimate", estimatePay);
			out.put("coupon", couponOut);
			out.put("groups", sum.get("groups"));
			out.put("items", sum.get("items"));
			out.put("advice", advice);
			out.put("note", "未含配送费；优惠与到手价以结算页试算为准");
			return json(out);
		}
		catch (RuntimeException e) {
			log.warn("AI 工具 analyzeMyCart 失败 memberId={}: {}", memberId, e.toString());
			return fail("购物袋分析暂时失败，请稍后再试");
		}
	}

	/* ==================== 7. 最近订单 ==================== */

	@Tool(name = "listMyOrders", description = "查询当前顾客最近的订单：订单号、门店、状态（待支付/备货中/配送中/已完成等）、商品摘要、金额、下单时间、自提码或预计送达时间。"
			+ "用户问“我的订单到哪了/最近买了什么/订单什么状态”时调用。")
	public String listMyOrders(
			@ToolParam(required = false, description = "筛选：ALL=全部（默认），UNPAID=待支付，PROCESSING=进行中（备货/配送/待取货），DONE=已完成/已取消") String statusGroup,
			@ToolParam(required = false, description = "返回条数，默认 5，最大 10") Integer limit) {
		try {
			int max = Math.max(1, Math.min(limit == null ? 5 : limit, 10));
			String g = StringUtils.hasText(statusGroup) ? statusGroup.trim().toUpperCase() : "ALL";
			ApiResult<List<Map<String, Object>>> res = omsRemote.recentOrders(memberId, g.equals("ALL") ? max : 10);
			if (res == null || !ApiResult.SUCCESS_CODE.equals(res.getCode()) || res.getData() == null) {
				return fail("订单暂时查不到，请稍后再试");
			}
			List<Map<String, Object>> orders = new ArrayList<>();
			for (Map<String, Object> o : res.getData()) {
				Object st = o.get("status");
				String statusText = Objects.toString(o.get("statusText"), "");
				if ("UNPAID".equals(g) && !statusText.contains("待支付") && !statusText.contains("待付款")) {
					continue;
				}
				if ("PROCESSING".equals(g) && (statusText.contains("待支付") || statusText.contains("待付款")
						|| statusText.contains("已完成") || statusText.contains("已取消") || statusText.contains("已关闭")
						|| statusText.contains("退款"))) {
					continue;
				}
				if ("DONE".equals(g) && !(statusText.contains("已完成") || statusText.contains("已取消")
						|| statusText.contains("已关闭") || statusText.contains("退款"))) {
					continue;
				}
				Map<String, Object> m = new LinkedHashMap<>();
				m.put("orderNo", o.get("orderNo"));
				m.put("storeName", o.get("storeName"));
				m.put("status", st);
				m.put("statusText", statusText);
				m.put("fulfillmentText", o.get("fulfillmentText"));
				m.put("itemsText", o.get("itemsText"));
				m.put("amount", o.get("amount"));
				m.put("createTimeText", o.get("createTimeText"));
				if (StringUtils.hasText(Objects.toString(o.get("pickupCode"), null))) {
					m.put("pickupCode", o.get("pickupCode"));
				}
				if (StringUtils.hasText(Objects.toString(o.get("etaText"), null))) {
					m.put("etaText", o.get("etaText"));
				}
				orders.add(m);
				if (orders.size() >= max) {
					break;
				}
			}
			Map<String, Object> out = new LinkedHashMap<>();
			out.put("ok", true);
			out.put("count", orders.size());
			out.put("orders", orders);
			out.put("note", orders.isEmpty() ? "没有符合条件的订单" : "订单详情与售后操作请引导顾客在「订单」页查看");
			return json(out);
		}
		catch (RuntimeException e) {
			log.warn("AI 工具 listMyOrders 失败 memberId={}: {}", memberId, e.toString());
			return fail("订单暂时查不到，请稍后再试");
		}
	}

	/* ==================== 8. 门店与今日鲜报 ==================== */

	@Tool(name = "getStoreInfo", description = "查询顾客端当前门店信息（门店名、地址、营业时间、是否支持配送/自提）和今日鲜报（天气、今日到货批次数、今晨到货商品及时间、当季推荐、在售款数、默认批次号）。"
			+ "用户问“门店在哪/几点营业/能配送吗/今天天气怎么样/今天新到了什么/今日鲜报/当季有什么”时调用；includeAllStores=true 时附带全部门店列表。")
	public String getStoreInfo(
			@ToolParam(required = false, description = "是否同时返回全部门店列表，默认 false") Boolean includeAllStores) {
		try {
			MallHomeVO home = home();
			if (home == null) {
				return fail("门店信息暂时查不到，请稍后再试");
			}
			Map<String, Object> out = new LinkedHashMap<>();
			out.put("ok", true);
			MallStoreVO st = home.getStore();
			if (st != null) {
				Map<String, Object> sm = new LinkedHashMap<>();
				sm.put("storeId", st.getStoreId());
				sm.put("storeName", st.getStoreName());
				sm.put("address", st.getAddress());
				sm.put("businessHours", st.getBusinessHours());
				sm.put("supportsDelivery", st.getSupportsDelivery());
				sm.put("supportsPickup", st.getSupportsPickup());
				sm.put("isDefault", st.getIsDefault());
				out.put("store", sm);
			}
			FreshBriefVO f = home.getFresh();
			List<Map<String, Object>> todayNew = new ArrayList<>();
			List<String> seasonNames = new ArrayList<>();
			if (home.getProducts() != null) {
				for (ProductCardVO p : home.getProducts()) {
					ProductMetaVO meta = p.getMeta();
					if (meta == null) {
						continue;
					}
					if (Boolean.TRUE.equals(meta.getFresh())) {
						Map<String, Object> nm = new LinkedHashMap<>();
						nm.put("skuId", p.getSkuId());
						nm.put("name", p.getName());
						nm.put("arriveTime", meta.getArriveTime());
						nm.put("why", whyOf(p));
						todayNew.add(nm);
					}
					if (Boolean.TRUE.equals(meta.getSeason())) {
						seasonNames.add(p.getName());
					}
				}
			}
			if (f != null) {
				Map<String, Object> fm = new LinkedHashMap<>();
				fm.put("weatherText", f.getWeatherText());
				fm.put("todayBatchCount", f.getTodayBatchCount());
				fm.put("arrivedNames", f.getArrivedNames());
				fm.put("seasonNames", f.getSeasonNames());
				fm.put("totalSku", f.getTotalSku());
				fm.put("defaultBatchNo", f.getDefaultBatchNo());
				out.put("fresh", fm);
			}
			out.put("todayNew", todayNew);
			out.put("seasonProducts", seasonNames);
			if (Boolean.TRUE.equals(includeAllStores)) {
				List<Map<String, Object>> stores = new ArrayList<>();
				try {
					for (MallStoreVO s : catalog.stores()) {
						Map<String, Object> sm = new LinkedHashMap<>();
						sm.put("storeId", s.getStoreId());
						sm.put("storeName", s.getStoreName());
						sm.put("address", s.getAddress());
						sm.put("businessHours", s.getBusinessHours());
						sm.put("supportsDelivery", s.getSupportsDelivery());
						sm.put("supportsPickup", s.getSupportsPickup());
						sm.put("isDefault", s.getIsDefault());
						stores.add(sm);
					}
				}
				catch (RuntimeException e) {
					log.warn("AI 工具 getStoreInfo 全部门店失败: {}", e.toString());
				}
				out.put("allStores", stores);
			}
			return json(out);
		}
		catch (RuntimeException e) {
			log.warn("AI 工具 getStoreInfo 失败 memberId={}: {}", memberId, e.toString());
			return fail("门店信息暂时查不到，请稍后再试");
		}
	}

	/* ==================== 9. 批次溯源 ==================== */

	@Tool(name = "traceBatch", description = "按批次号查询鲜果溯源护照：产地/供应商/质检结果/冷链温度/到店时间（4 段时间线）与 4 格检测结果。"
			+ "用户问“这批能溯源吗/某某批次怎么样/检测合格吗”时调用；若手上没有批次号，先调用 queryProducts 或 recommendProducts 获取 batchNo。")
	public String traceBatch(
			@ToolParam(description = "批次号，例如 B20261102-01") String batchNo) {
		try {
			if (!StringUtils.hasText(batchNo)) {
				return fail("需要先提供批次号，例如 B20261102-01");
			}
			ApiResult<Map<String, Object>> res = stkRemote.batchPassport(batchNo.trim());
			if (res == null || !ApiResult.SUCCESS_CODE.equals(res.getCode()) || res.getData() == null) {
				Map<String, Object> out = new LinkedHashMap<>();
				out.put("ok", false);
				out.put("message", res == null || !StringUtils.hasText(res.getMessage()) ? "没有查到该批次的溯源信息" : res.getMessage());
				return json(out);
			}
			Map<String, Object> out = new LinkedHashMap<>();
			out.put("ok", true);
			out.put("batchNo", batchNo.trim());
			out.put("passport", res.getData());
			return json(out);
		}
		catch (RuntimeException e) {
			log.warn("AI 工具 traceBatch 失败 batchNo={}: {}", batchNo, e.toString());
			return fail("溯源信息暂时查不到，请稍后再试");
		}
	}

	/* ==================== 内部查询辅助（不暴露给模型） ==================== */

	private synchronized MallHomeVO home() {
		if (!homeLoaded) {
			homeLoaded = true;
			try {
				homeCache = catalog.home(storeId, memberId);
			}
			catch (RuntimeException e) {
				log.warn("AI 工具读取首页目录失败 memberId={}: {}", memberId, e.toString());
				homeCache = null;
			}
		}
		return homeCache;
	}

	private List<ProductCardVO> firstProducts(MallHomeVO home, int max) {
		if (home == null || home.getProducts() == null) {
			return List.of();
		}
		return home.getProducts().stream().filter(Objects::nonNull).limit(max).collect(Collectors.toList());
	}

	private List<ProductCardVO> findByKeyword(String keyword, int max) {
		try {
			var page = catalog.products(storeId, null, keyword, 1, max, memberId);
			if (page != null && page.getRecords() != null && !page.getRecords().isEmpty()) {
				return page.getRecords().stream().filter(Objects::nonNull).limit(max).collect(Collectors.toList());
			}
		}
		catch (RuntimeException e) {
			log.warn("AI 工具关键词搜索失败 keyword={}: {}", keyword, e.toString());
		}
		// 兜底：在首页商品里做本地匹配（名称/拼音/品类/产地/AI 标签）
		MallHomeVO home = home();
		if (home == null || home.getProducts() == null) {
			return List.of();
		}
		String kw = keyword.toLowerCase();
		List<ProductCardVO> hit = new ArrayList<>();
		for (ProductCardVO p : home.getProducts()) {
			if (p == null) {
				continue;
			}
			String hay = String.join("|",
					Objects.toString(p.getName(), ""),
					Objects.toString(p.getPinyin(), ""),
					Objects.toString(p.getCategoryName(), ""),
					Objects.toString(p.getOrigin(), ""),
					Objects.toString(p.getDesc(), ""),
					p.getMeta() == null ? "" : Objects.toString(p.getMeta().getAiTag(), ""),
					p.getMeta() == null ? "" : Objects.toString(p.getMeta().getAiWhy(), ""))
				.toLowerCase();
			if (hay.contains(kw)) {
				hit.add(p);
				if (hit.size() >= max) {
					break;
				}
			}
		}
		return hit;
	}

	private List<ProductCardVO> pickByMode(List<ProductCardVO> pool, String mode, int max) {
		if (pool == null || pool.isEmpty()) {
			return List.of();
		}
		List<ProductCardVO> list = new ArrayList<>();
		switch (mode) {
			case "vc" -> {
				list = pool.stream()
					.filter(p -> p.getMeta() != null && p.getMeta().getVcMg() != null)
					.sorted((a, b) -> b.getMeta().getVcMg().compareTo(a.getMeta().getVcMg()))
					.collect(Collectors.toList());
			}
			case "new" -> {
				list = pool.stream()
					.filter(p -> p.getMeta() != null && Boolean.TRUE.equals(p.getMeta().getFresh()))
					.sorted(Comparator.comparing((ProductCardVO p) -> Objects.toString(p.getMeta().getArriveTime(), "99:99")))
					.collect(Collectors.toList());
			}
			case "season" -> {
				list = pool.stream()
					.filter(p -> p.getMeta() != null && Boolean.TRUE.equals(p.getMeta().getSeason()))
					.collect(Collectors.toList());
			}
			case "gift" -> {
				List<ProductCardVO> tagged = pool.stream()
					.filter(p -> p.getMeta() != null && "送礼".equals(p.getMeta().getAiTag()))
					.collect(Collectors.toList());
				list.addAll(tagged);
				final List<ProductCardVO> giftPicked = list;
				pool.stream()
					.filter(p -> !giftPicked.contains(p))
					.filter(p -> p.getName() != null && p.getName().matches(".*(礼盒|车厘子|樱桃|榴莲|蓝莓|阳光玫瑰|猕猴桃).*"))
					.forEach(list::add);
				if (list.isEmpty()) {
					list = pool.stream()
						.sorted((a, b) -> nvl(b.getListPrice()).compareTo(nvl(a.getListPrice())))
						.collect(Collectors.toList());
				}
			}
			case "value" -> {
				list = pool.stream()
					.sorted(Comparator.comparing((ProductCardVO p) -> priceNow(p)))
					.collect(Collectors.toList());
			}
			case "weather" -> {
				list = pool.stream()
					.filter(p -> p.getMeta() != null && p.getMeta().getAiTag() != null
							&& (p.getMeta().getAiTag().contains("解渴") || p.getMeta().getAiTag().contains("多汁")))
					.collect(Collectors.toList());
				final List<ProductCardVO> weatherPicked = list;
				pool.stream()
					.filter(p -> !weatherPicked.contains(p))
					.filter(p -> p.getName() != null && p.getName().matches(".*(番茄|圣女果|西瓜|橙|梨|椰).*"))
					.forEach(list::add);
				if (list.isEmpty()) {
					list = new ArrayList<>(pool);
				}
			}
			default -> {
				list = new ArrayList<>(pool);
			}
		}
		return list.stream().filter(Objects::nonNull).limit(max).collect(Collectors.toList());
	}

	/** 购物袋汇总（逐件原价/会员优惠/临期活动让利/折后金额 + 按门店分组）。 */
	private Map<String, Object> summarizeCart() {
		Map<String, Object> emptyOut = new LinkedHashMap<>();
		CartVO cart;
		try {
			cart = cartService.cart(memberId);
		}
		catch (RuntimeException e) {
			log.warn("AI 工具读取购物袋失败 memberId={}: {}", memberId, e.toString());
			cart = null;
		}
		List<CartItemVO> rawItems = cart == null || cart.getItems() == null ? List.of() : cart.getItems();
		int invalidCount = cart == null || cart.getInvalidCount() == null ? 0 : cart.getInvalidCount();
		if (rawItems.isEmpty()) {
			emptyOut.put("empty", true);
			emptyOut.put("invalidCount", invalidCount);
			return emptyOut;
		}
		BigDecimal subtotal = ZERO;
		BigDecimal memberSaving = ZERO;
		BigDecimal promoSaving = ZERO;
		BigDecimal afterMember = ZERO;
		boolean promoApplied = false;
		List<Map<String, Object>> itemsOut = new ArrayList<>();
		Map<Long, List<Map<String, Object>>> byStore = new LinkedHashMap<>();
		Map<Long, Map<String, Object>> groupAgg = new LinkedHashMap<>();
		for (CartItemVO it : rawItems) {
			ProductCardVO sku = it.getSku();
			if (sku == null) {
				continue;
			}
			BigDecimal qty = it.getQty() == null ? BigDecimal.ONE : it.getQty();
			boolean loose = Boolean.TRUE.equals(sku.getLoose());
			BigDecimal factor = loose ? qty.divide(HALF, 6, RoundingMode.HALF_UP) : qty;
			BigDecimal list = nvl(sku.getListPrice());
			BigDecimal deal = sku.getDealPrice() != null ? sku.getDealPrice() : list;
			int type = sku.getDealPriceType() == null ? 0 : sku.getDealPriceType();
			BigDecimal originalLine = round2(list.multiply(factor));
			BigDecimal lineAmount = round2(deal.multiply(factor));
			BigDecimal lineSaving = type == 1 ? round2(list.subtract(deal).max(ZERO).multiply(factor)) : ZERO;
			BigDecimal linePromo = (type == 2 || type == 5)
					? round2(list.subtract(deal).max(ZERO).multiply(factor)) : ZERO;
			if (type == 1 || type == 2 || type == 5) {
				promoApplied = true;
			}
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("skuId", sku.getSkuId());
			m.put("name", sku.getName());
			m.put("storeId", sku.getStoreId());
			m.put("storeName", sku.getStoreName());
			m.put("qty", qty);
			m.put("unit", sku.getUnit());
			m.put("loose", loose);
			m.put("listPrice", round2(list));
			m.put("dealPrice", round2(deal));
			m.put("priceTag", priceTag(type));
			m.put("nearExpiry", Boolean.TRUE.equals(sku.getNearExpiry()) || type == 5);
			m.put("remainingDays", sku.getRemainingDays());
			m.put("originalLine", originalLine);
			m.put("memberSaving", lineSaving);
			m.put("promoSaving", linePromo);
			m.put("lineAmount", lineAmount);
			itemsOut.add(m);

			Long sid = sku.getStoreId() == null ? 0L : sku.getStoreId();
			byStore.computeIfAbsent(sid, k -> new ArrayList<>()).add(m);
			Map<String, Object> agg = groupAgg.computeIfAbsent(sid, k -> {
				Map<String, Object> g = new LinkedHashMap<>();
				g.put("storeId", sid);
				g.put("storeName", sku.getStoreName());
				g.put("itemCount", 0);
				g.put("subtotal", ZERO);
				g.put("memberSaving", ZERO);
				g.put("promoSaving", ZERO);
				g.put("afterMember", ZERO);
				return g;
			});
			agg.put("itemCount", ((Number) agg.get("itemCount")).intValue() + 1);
			agg.put("subtotal", round2((BigDecimal) agg.get("subtotal")).add(originalLine));
			agg.put("memberSaving", round2((BigDecimal) agg.get("memberSaving")).add(lineSaving));
			agg.put("promoSaving", round2((BigDecimal) agg.get("promoSaving")).add(linePromo));
			agg.put("afterMember", round2((BigDecimal) agg.get("afterMember")).add(lineAmount));

			subtotal = subtotal.add(originalLine);
			memberSaving = memberSaving.add(lineSaving);
			promoSaving = promoSaving.add(linePromo);
			afterMember = afterMember.add(lineAmount);
		}
		Map<String, Object> out = new LinkedHashMap<>();
		out.put("empty", itemsOut.isEmpty());
		out.put("invalidCount", invalidCount);
		out.put("itemCount", itemsOut.size());
		out.put("storeCount", groupAgg.size());
		out.put("subtotal", round2(subtotal));
		out.put("memberSaving", round2(memberSaving));
		out.put("promoSaving", round2(promoSaving));
		out.put("afterMember", round2(afterMember));
		out.put("promoApplied", promoApplied);
		out.put("items", itemsOut);
		out.put("groups", new ArrayList<>(groupAgg.values()));
		return out;
	}

	private static Map<String, Object> totalsMap(BigDecimal subtotal, BigDecimal memberSaving, BigDecimal promoSaving,
			BigDecimal afterMember) {
		Map<String, Object> t = new LinkedHashMap<>();
		t.put("subtotalOriginal", round2(subtotal));
		t.put("memberSaving", round2(memberSaving));
		t.put("promoSaving", round2(promoSaving));
		t.put("afterMember", round2(afterMember));
		return t;
	}

	private static String priceTag(int type) {
		return switch (type) {
			case 1 -> "会员价";
			case 2 -> "活动价";
			case 5 -> "临期特价";
			default -> "原价";
		};
	}

	private static BigDecimal priceNow(ProductCardVO p) {
		BigDecimal list = nvl(p.getListPrice());
		return p.getDealPrice() != null ? p.getDealPrice() : list;
	}

	private Map<String, Object> cardLite(ProductCardVO p) {
		ProductMetaVO meta = p.getMeta();
		Map<String, Object> m = new LinkedHashMap<>();
		m.put("skuId", p.getSkuId());
		m.put("name", p.getName());
		m.put("iconKey", p.getIconKey());
		m.put("imageUrl", p.getImageUrl());
		m.put("categoryName", p.getCategoryName());
		m.put("spec", p.getSpec());
		m.put("unit", p.getUnit());
		m.put("loose", p.getLoose());
		m.put("origin", p.getOrigin());
		m.put("listPrice", nvl(p.getListPrice()));
		m.put("dealPrice", nvl(p.getDealPrice() != null ? p.getDealPrice() : p.getListPrice()));
		m.put("dealPriceType", p.getDealPriceType());
		m.put("priceTag", priceTag(p.getDealPriceType() == null ? 0 : p.getDealPriceType()));
		m.put("memberPrice", p.getMemberPrice());
		m.put("nearExpiry", p.getNearExpiry());
		m.put("remainingDays", p.getRemainingDays());
		m.put("sellableQty", p.getSellableQty());
		m.put("batchNo", p.getBatchNo());
		m.put("aiTag", meta == null ? null : meta.getAiTag());
		m.put("aiWhy", meta == null ? null : meta.getAiWhy());
		m.put("vcMg", meta == null ? null : meta.getVcMg());
		m.put("arriveTime", meta == null ? null : meta.getArriveTime());
		m.put("season", meta == null ? null : meta.getSeason());
		m.put("fresh", meta == null ? null : meta.getFresh());
		m.put("storeId", p.getStoreId());
		m.put("storeName", p.getStoreName());
		m.put("pickupOnly", p.getPickupOnly());
		return m;
	}

	private String whyOf(ProductCardVO p) {
		if (p.getMeta() != null && StringUtils.hasText(p.getMeta().getAiWhy())) {
			return p.getMeta().getAiWhy();
		}
		if (Boolean.TRUE.equals(p.getNearExpiry()) && p.getRemainingDays() != null) {
			return "临期特价，剩余效期 " + p.getRemainingDays() + " 天";
		}
		return p.getSpec();
	}

	private String badgeOf(ProductCardVO p, String uiMode) {
		ProductMetaVO meta = p.getMeta();
		if ("vc".equals(uiMode)) {
			BigDecimal vc = meta == null ? null : meta.getVcMg();
			return "维C " + (vc == null ? 0 : vc.stripTrailingZeros().toPlainString()) + "mg";
		}
		if ("new".equals(uiMode)) {
			return meta != null && StringUtils.hasText(meta.getArriveTime()) ? meta.getArriveTime() : "今晨";
		}
		if ("season".equals(uiMode)) {
			return "当季";
		}
		if (meta != null && StringUtils.hasText(meta.getAiTag())) {
			return meta.getAiTag();
		}
		return StringUtils.hasText(p.getBadgeText()) ? p.getBadgeText() : "有货";
	}

	private static String normalizeMode(String mode) {
		if (!StringUtils.hasText(mode)) {
			return "hot";
		}
		String m = mode.trim().toLowerCase();
		if (m.contains("vc") || m.contains("维c") || m.contains("维 c") || m.contains("vitamin")) {
			return "vc";
		}
		if (m.contains("new") || m.contains("新到") || m.contains("fresh") || m.contains("刚")) {
			return "new";
		}
		if (m.contains("season") || m.contains("当季") || m.contains("应季")) {
			return "season";
		}
		if (m.contains("gift") || m.contains("送")) {
			return "gift";
		}
		if (m.contains("value") || m.contains("便宜") || m.contains("划算") || m.contains("economy")) {
			return "value";
		}
		if (m.contains("weather") || m.contains("天气") || m.contains("解渴") || m.contains("补水")) {
			return "weather";
		}
		return "hot";
	}

	private static int defaultLimit(String mode, boolean keyword) {
		if (keyword) {
			return 4;
		}
		return switch (mode) {
			case "vc", "new", "season" -> 4;
			case "gift", "value" -> 3;
			case "weather" -> 2;
			default -> 4;
		};
	}

	private static BigDecimal estimateCouponSave(CouponOptionVO o, BigDecimal amount) {
		return estimateCouponSave(o.getCouponType(), o.getDiscountAmount(), o.getDiscountRate(), amount);
	}

	/** 估算券能省多少：满减取面额（不超过金额），折扣按 (1-折扣率)×金额。 */
	private static BigDecimal estimateCouponSave(Integer type, BigDecimal discountAmount, BigDecimal discountRate,
			BigDecimal amount) {
		if (amount == null || amount.signum() <= 0) {
			return ZERO;
		}
		if (type != null && type == 2) {
			BigDecimal rate = discountRate == null ? BigDecimal.ONE : discountRate;
			if (rate.signum() > 0 && rate.compareTo(BigDecimal.ONE) <= 0) {
				return round2(amount.multiply(BigDecimal.ONE.subtract(rate)));
			}
		}
		return round2(nvl(discountAmount).min(amount));
	}

	private static String couponTypeText(Integer type) {
		if (type == null) {
			return "优惠券";
		}
		return switch (type) {
			case 1 -> "满减券";
			case 2 -> "折扣券";
			default -> "优惠券";
		};
	}

	private static String couponFaceText(MemberCouponBriefVO c) {
		return couponFaceText(c.getCouponType(), c.getDiscountAmount(), c.getDiscountRate(), c.getThresholdAmount());
	}

	private static String couponFaceText(Integer type, BigDecimal discountAmount, BigDecimal discountRate,
			BigDecimal threshold) {
		String face;
		if (type != null && type == 2 && discountRate != null) {
			face = discountText(discountRate) + "折";
		}
		else {
			face = "减 ¥" + money(nvl(discountAmount));
		}
		if (threshold != null && threshold.signum() > 0) {
			face += "（满 ¥" + money(threshold) + " 可用）";
		}
		return face;
	}

	private static String discountText(BigDecimal rate) {
		if (rate == null || rate.compareTo(BigDecimal.ONE) >= 0) {
			return "无折扣";
		}
		BigDecimal tenth = rate.multiply(BigDecimal.TEN).setScale(1, RoundingMode.HALF_UP).stripTrailingZeros();
		return tenth.toPlainString().replace(".0", "");
	}

	private static String money(BigDecimal v) {
		return nvl(v).setScale(2, RoundingMode.HALF_UP).toPlainString();
	}

	private static BigDecimal nvl(BigDecimal v) {
		return v == null ? ZERO : v;
	}

	private static BigDecimal round2(BigDecimal v) {
		return nvl(v).setScale(2, RoundingMode.HALF_UP);
	}

	private String fail(String message) {
		Map<String, Object> out = new LinkedHashMap<>();
		out.put("ok", false);
		out.put("message", message);
		return json(out);
	}

	private void emitUi(Map<String, Object> payload) {
		if (uiSink == null) {
			return;
		}
		try {
			uiSink.accept(payload);
		}
		catch (RuntimeException e) {
			log.debug("发送 ui 载荷失败: {}", e.toString());
		}
	}

	private String json(Object value) {
		try {
			return objectMapper.writeValueAsString(value);
		}
		catch (Exception e) {
			log.warn("AI 工具结果序列化失败: {}", e.toString());
			return "{\"ok\":false,\"message\":\"结果序列化失败\"}";
		}
	}

}