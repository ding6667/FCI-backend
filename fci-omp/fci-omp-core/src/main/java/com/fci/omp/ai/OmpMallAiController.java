package com.fci.omp.ai;

import com.fci.common.api.ApiResult;
import com.fci.security.web.CurrentMemberResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

/**
 * 顾客端「问果 AI」接口（网关 /api/omp/m/ai/**，会员令牌，MALL_MEMBER 权限）。
 *
 * <p>会员 ID 只从网关注入的 X-Member-Id 头解析。</p>
 */
@RestController
@RequestMapping("/m/ai")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('MALL_MEMBER')")
@Tag(name = "顾客端-问果AI")
public class OmpMallAiController {

	private final MallAiService aiService;

	private final CurrentMemberResolver currentMember;

	@GetMapping("/status")
	@Operation(summary = "AI 状态（是否开通 + 生效模型名；前端据此选择流式或本地规则兜底）")
	public ApiResult<Map<String, Object>> status() {
		return ApiResult.ok(aiService.status());
	}

	@PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	@Operation(summary = "AI 流式对话（SSE 事件：delta / ui / done / error / unavailable）")
	public SseEmitter chat(@RequestBody(required = false) MallAiChatCmd cmd) {
		long memberId = currentMember.requireId();
		return aiService.chat(memberId, cmd == null ? new MallAiChatCmd() : cmd);
	}

}