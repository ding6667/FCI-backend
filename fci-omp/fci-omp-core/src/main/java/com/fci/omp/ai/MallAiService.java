package com.fci.omp.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fci.common.api.ApiResult;
import com.fci.crm.api.RemoteCrmService;
import com.fci.crm.dto.MallDtos.MemberBriefVO;
import com.fci.oms.api.RemoteOrderService;
import com.fci.omp.dto.mall.MallDtos.MallStoreVO;
import com.fci.omp.service.MallCartService;
import com.fci.omp.service.MallCatalogService;
import com.fci.stk.api.RemoteStkBatchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.Disposable;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * 问果 AI 服务：Spring AI ChatClient 流式对话 + 只读工具调用，SSE 事件协议：
 * <ul>
 *   <li>{@code delta}：{"text":"增量文本"}</li>
 *   <li>{@code ui}：工具产生的结构化界面载荷，如 {"type":"reco","mode":"vc","skuIds":[...],"items":[...]}</li>
 *   <li>{@code done}：{"text":"完整文本","uiCount":n,"elapsedMs":n}</li>
 *   <li>{@code error}：{"code":"...","message":"..."}</li>
 *   <li>{@code unavailable}：未配置 OPENAI_API_KEY / 开关关闭，前端应回退本地规则</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MallAiService {

	private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

	private final OmpAiProperties props;

	private final MallAiModelConfig modelConfig;

	private final ObjectProvider<OpenAiChatModel> chatModelProvider;

	private final MallCatalogService catalogService;

	private final MallCartService cartService;

	private final RemoteCrmService crmRemote;

	private final RemoteOrderService omsRemote;

	private final RemoteStkBatchService stkRemote;

	private final ObjectMapper objectMapper;

	/* ==================== 状态 ==================== */

	public Map<String, Object> status() {
		boolean enabled = isAvailable();
		Map<String, Object> m = new LinkedHashMap<>();
		m.put("enabled", enabled);
		m.put("model", enabled ? modelConfig.resolveModelName() : null);
		m.put("provider", "openai-compatible");
		m.put("capabilities", List.of("stream", "tools", "reco_cards"));
		return m;
	}

	private boolean isAvailable() {
		return props.isEnabled() && modelConfig.apiKeyPresent() && chatModelProvider.getIfAvailable() != null;
	}

	/* ==================== 流式对话 ==================== */

	public SseEmitter chat(long memberId, MallAiChatCmd cmd) {
		SseEmitter emitter = new SseEmitter(Math.max(15L, props.getTimeoutSeconds()) * 1000L);
		if (!isAvailable()) {
			sendEvent(emitter, "unavailable", Map.of("message", "AI 服务未开通，已切回本地挑果助手"));
			completeQuietly(emitter);
			return emitter;
		}
		OpenAiChatModel model = chatModelProvider.getIfAvailable();
		if (model == null) {
			sendEvent(emitter, "unavailable", Map.of("message", "AI 服务未开通，已切回本地挑果助手"));
			completeQuietly(emitter);
			return emitter;
		}
		String userText = cmd == null || cmd.getMessage() == null ? "" : cmd.getMessage().trim();
		if (userText.isEmpty()) {
			sendEvent(emitter, "error", Map.of("code", "AI_BAD_REQUEST", "message", "想问点什么？先输入问题再发送"));
			completeQuietly(emitter);
			return emitter;
		}
		int maxInput = Math.max(100, props.getMaxInputChars());
		if (userText.length() > maxInput) {
			userText = userText.substring(0, maxInput);
		}
		final String input = userText;
		final Long storeId = cmd.getStoreId();

		AtomicBoolean closed = new AtomicBoolean(false);
		AtomicReference<Disposable> subRef = new AtomicReference<>();
		emitter.onCompletion(() -> {
			closed.set(true);
			disposeQuietly(subRef.get());
		});
		emitter.onTimeout(() -> {
			closed.set(true);
			disposeQuietly(subRef.get());
			sendEvent(emitter, "error", Map.of("code", "AI_TIMEOUT", "message", "AI 响应超时了，请稍后再问一次"));
			completeQuietly(emitter);
		});
		emitter.onError(e -> {
			closed.set(true);
			disposeQuietly(subRef.get());
		});

		try {
			List<Message> history = buildHistory(cmd == null ? null : cmd.getHistory());
			String system = buildSystemPrompt(memberId, storeId);
			StringBuilder acc = new StringBuilder();
			AtomicInteger uiCount = new AtomicInteger();
			long start = System.currentTimeMillis();
			// 工具产生的 ui 载荷先暂存，等第一段正文 delta 到达后再随文字一起下发，
			// 避免“推荐卡片先蹦出来、文字半天才出现”的倒序体验（多工具调用时也按正文→卡片顺序呈现）。
			Queue<Map<String, Object>> pendingUi = new ConcurrentLinkedQueue<>();
			Runnable flushUi = () -> {
				Map<String, Object> pending;
				while ((pending = pendingUi.poll()) != null) {
					sendEvent(emitter, "ui", pending);
				}
			};
			Consumer<Map<String, Object>> uiSink = payload -> {
				if (closed.get()) {
					return;
				}
				uiCount.incrementAndGet();
				pendingUi.add(payload);
			};
			MallAiTools tools = new MallAiTools(memberId, storeId, catalogService, cartService, crmRemote, omsRemote,
					stkRemote, objectMapper, uiSink, props);
			ToolCallback[] callbacks = ToolCallbacks.from(tools);

			ChatClient.ChatClientRequestSpec spec = ChatClient.create(model).prompt().system(system);
			if (!history.isEmpty()) {
				spec = spec.messages(history);
			}
			spec = spec.user(input).toolCallbacks(callbacks);

			log.info("AI 对话开始 memberId={} history={} inputLen={}", memberId, history.size(), input.length());
			Disposable sub = spec.stream().content().subscribe(chunk -> {
				if (closed.get() || chunk == null || chunk.isEmpty()) {
					return;
				}
				acc.append(chunk);
				sendEvent(emitter, "delta", Map.of("text", chunk));
				// 第一段正文已发出：把暂存的推荐卡片载荷紧接着下发（空队列时为空操作）
				flushUi.run();
			}, err -> {
				log.warn("AI 流式对话失败 memberId={}: {}", memberId, rootMessage(err));
				if (!closed.get()) {
					if (acc.length() > 0) {
						// 已有部分正文：把暂存卡片补发，让用户至少能看到已有的结果
						flushUi.run();
					}
					Map<String, Object> errPayload = new LinkedHashMap<>();
					errPayload.put("code", "AI_UPSTREAM");
					errPayload.put("message", describeError(err));
					errPayload.put("partial", acc.length() > 0);
					sendEvent(emitter, "error", errPayload);
					completeQuietly(emitter);
				}
				closed.set(true);
			}, () -> {
				if (closed.get()) {
					return;
				}
				// 正常结束但模型没吐任何文字（极少见）：此时再补发卡片，至少推荐卡可见
				flushUi.run();
				Map<String, Object> done = new LinkedHashMap<>();
				done.put("text", acc.toString());
				done.put("uiCount", uiCount.get());
				done.put("elapsedMs", System.currentTimeMillis() - start);
				sendEvent(emitter, "done", done);
				completeQuietly(emitter);
				closed.set(true);
				log.info("AI 对话完成 memberId={} chars={} ui={} elapsedMs={}", memberId, acc.length(), uiCount.get(),
						System.currentTimeMillis() - start);
			});
			subRef.set(sub);
			if (closed.get()) {
				disposeQuietly(sub);
			}
		}
		catch (Exception e) {
			log.warn("AI 对话初始化失败 memberId={}: {}", memberId, rootMessage(e));
			sendEvent(emitter, "error", Map.of("code", "AI_INTERNAL", "message", "AI 暂时不可用，请稍后再试"));
			completeQuietly(emitter);
		}
		return emitter;
	}

	/* ==================== 历史消息 ==================== */

	private List<Message> buildHistory(List<MallAiChatCmd.HistoryItem> raw) {
		List<Message> list = new ArrayList<>();
		if (raw == null || raw.isEmpty()) {
			return list;
		}
		int maxChars = Math.max(80, props.getHistoryMessageMaxChars());
		for (MallAiChatCmd.HistoryItem h : raw) {
			if (h == null || !StringUtils.hasText(h.getContent()) || !StringUtils.hasText(h.getRole())) {
				continue;
			}
			String role = h.getRole().trim().toLowerCase(Locale.ROOT);
			String content = h.getContent().trim();
			if (content.length() > maxChars) {
				content = content.substring(0, maxChars);
			}
			if ("user".equals(role)) {
				list.add(new UserMessage(content));
			}
			else if ("assistant".equals(role)) {
				list.add(new AssistantMessage(content));
			}
		}
		int max = Math.max(2, props.getMaxHistoryMessages());
		if (list.size() > max) {
			list = new ArrayList<>(list.subList(list.size() - max, list.size()));
		}
		while (!list.isEmpty() && !(list.get(0) instanceof UserMessage)) {
			list.remove(0);
		}
		return list;
	}

	/* ==================== 系统提示词 ==================== */

	private String buildSystemPrompt(long memberId, Long storeId) {
		String memberText = "顾客（会员）";
		try {
			ApiResult<MemberBriefVO> res = crmRemote.memberBrief(memberId);
			if (res != null && ApiResult.SUCCESS_CODE.equals(res.getCode()) && res.getData() != null) {
				MemberBriefVO b = res.getData();
				memberText = (StringUtils.hasText(b.getNickname()) ? b.getNickname() : "顾客")
						+ "（" + (StringUtils.hasText(b.getLevelName()) ? b.getLevelName() : "普通") + "会员）";
			}
		}
		catch (RuntimeException e) {
			log.debug("AI 系统提示读取会员简报失败 memberId={}: {}", memberId, e.toString());
		}
		String storeText = "";
		try {
			MallStoreVO st = catalogService.resolveStore(storeId);
			if (st != null && StringUtils.hasText(st.getStoreName())) {
				storeText = "，当前门店：" + st.getStoreName()
						+ (Boolean.TRUE.equals(st.getSupportsDelivery()) ? "（支持配送与自提）" : "（仅支持到店自提）");
			}
		}
		catch (RuntimeException e) {
			log.debug("AI 系统提示读取门店失败 storeId={}: {}", storeId, e.toString());
		}
		LocalDateTime now = LocalDateTime.now();
		String weekday = now.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.CHINA);
		return """
				你是「果小鲜」，鲜果门店顾客端 App 内嵌的 AI 挑果助手（问果 AI）。现在是 %s（%s），当前顾客：%s%s。

				【能力边界（必须遵守）】
				1. 你只有只读查询能力：查门店在售商品与价格库存、按场景推荐商品、查会员资产（等级/折扣/积分/成长值/可用券数）、查券包、试算优惠券搭配、分析当前购物袋、查最近订单、查门店与今日鲜报、查批次溯源。
				2. 你不能替顾客修改任何数据：不能加购、下单、支付、取消订单、领券、改地址。顾客要加购时，只提示点推荐卡片上的「+」或「一键加入购物袋」即可（推荐卡片会自动展示在界面上）；不要问“要不要我帮你加购/帮你下单”，其他写入操作请引导顾客到对应页面自己操作。
				3. 只要问题涉及门店、商品、价格、库存、积分、会员折扣、优惠券、购物袋、订单、天气鲜报、溯源，必须先调用工具拿真实数据再回答，禁止编造。
				4. 回答里提到的每一款商品、每一个价格/规格/积分/优惠数字都必须来自工具返回结果，绝不能凭常识补充工具结果以外的商品（例如不要提门店没有的“猕猴桃”“现切橙子”）或参数。

				【工具使用指引（按问题对号入座）】
				- 「缺维C吃什么 / 维C高的水果 / 今天吃什么 / 有什么推荐 / 今天新到了什么 / 当季必吃 / 送人怎么挑 / 便宜划算的 / 天气干吃什么 / 随便看看」等一切推荐类问题 → 必须调用 recommendProducts：把需求映射到 mode（vc / new / season / gift / value / weather / hot），找某具体商品用 keyword。该工具会自动把推荐卡片渲染到界面上，你回答时不要再逐条复述商品参数，也不要提工具结果以外的商品。
				- 「某商品有没有货 / 多少钱 / 库存多少 / 哪个便宜 / 批次号」→ queryProducts；「批次能不能溯源 / 检测合格吗」→ traceBatch（没有批次号先 queryProducts 或 recommendProducts 拿 batchNo）。
				- 「我有多少积分 / 什么会员 / 打几折 / 还差多少升级 / 有几张券」→ getMemberWallet；「我有哪些券 / 券包 / 券什么时候过期」→ listMyCoupons。
				- 「怎么搭配优惠券 / 用哪张券划算 / 凑单 / 满减」→ adviseCoupons；「购物车/购物袋买得划不划算 / 一共多少钱 / 有没有更省的」→ analyzeMyCart。
				- 「订单到哪了 / 最近买了什么 / 订单状态」→ listMyOrders；「门店在哪 / 几点营业 / 能配送吗 / 今天天气 / 今日鲜报 / 今天新到了什么」→ getStoreInfo（新到商品也可用 recommendProducts(mode=new) 让界面出推荐卡）。
				- 金额单位是人民币元；折扣率 0.9 表示 9 折；工具返回 ok=false 时如实告知暂时查不到，不要猜测；工具没调用成功就再调用一次或如实说明。

				【回答风格】
				- 用简体中文，口语化、简短直接：通常 2–4 句，控制在 120 字以内（列举多款或解释优惠时可略长）。
				- 直接输出给顾客看的正文：不要输出 JSON、Markdown 表格、代码块，也不要提“工具/函数/接口/数据库/调用”等字眼。
				- 最多用 1–2 个应景 emoji，不要堆砌。
				- 价格写 ¥6.9 这种一位小数形式；推荐理由要具体（维C含量、到货时间、当季、口感、适合人群等），且只能引用工具返回的数值。
				- 涉及优惠金额说明是估算，并以“结算页为准”收尾。
				""".formatted(TIME_FMT.format(now), weekday, memberText, storeText);
	}

	/* ==================== SSE 输出 ==================== */

	private void sendEvent(SseEmitter emitter, String name, Object payload) {
		try {
			String json = objectMapper.writeValueAsString(payload);
			synchronized (emitter) {
				emitter.send(SseEmitter.event().name(name).data(json));
			}
		}
		catch (Exception e) {
			// 客户端断开 / emitter 已完成时 send 会抛异常，忽略即可
			log.debug("SSE 发送失败 event={}: {}", name, e.toString());
		}
	}

	private void completeQuietly(SseEmitter emitter) {
		try {
			synchronized (emitter) {
				emitter.complete();
			}
		}
		catch (Exception ignored) {
			// already completed
		}
	}

	private static void disposeQuietly(Disposable d) {
		try {
			if (d != null && !d.isDisposed()) {
				d.dispose();
			}
		}
		catch (Exception ignored) {
			// ignore
		}
	}

	private static String rootMessage(Throwable t) {
		Throwable cur = t;
		while (cur.getCause() != null && cur.getCause() != cur) {
			cur = cur.getCause();
		}
		return cur.getClass().getSimpleName() + ": " + cur.getMessage();
	}

	/** 把上游异常转成顾客能懂的提示（不暴露密钥、URL 等内部信息）。 */
	private static String describeError(Throwable err) {
		String raw = rootMessage(err).toLowerCase(Locale.ROOT);
		if (raw.contains("401") || raw.contains("unauthorized") || raw.contains("invalid api key")) {
			return "AI 服务鉴权没通过，请检查环境变量里的密钥配置";
		}
		if (raw.contains("model") && (raw.contains("not found") || raw.contains("does not exist") || raw.contains("404"))) {
			return "AI 模型未就绪，请检查 OPENAI_MODEL_NAME 配置";
		}
		if (raw.contains("timeout") || raw.contains("timed out")) {
			return "AI 响应超时了，请稍后再问一次";
		}
		if (raw.contains("429") || raw.contains("rate limit") || raw.contains("quota")) {
			return "AI 当前有点忙，请稍后再问一次";
		}
		return "AI 暂时走神了，请稍后再问一次";
	}

}