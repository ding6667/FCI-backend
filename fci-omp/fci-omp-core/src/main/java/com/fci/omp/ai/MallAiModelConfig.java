package com.fci.omp.ai;

import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;

/**
 * 问果 AI 模型装配（OpenAI 兼容协议）。
 *
 * <p>为避免 Spring AI 自动装配把密钥/模型写进 yml，这里统一从环境变量读取：</p>
 * <ul>
 *   <li>{@code OPENAI_API_KEY}：必填，为空时不装配模型（{@code /m/ai/status} 返回 enabled=false，前端回退本地规则）；</li>
 *   <li>{@code OPENAI_BASE_URL}：可选，默认 {@code https://api.openai.com}。若已以 {@code /v1} 结尾（如百炼
 *   compatible-mode/v1），completions 路径改用 {@code /chat/completions}，避免拼出 {@code /v1/v1}；</li>
 *   <li>{@code OPENAI_MODEL_NAME}：可选，未设置时按端点给保守兜底（百炼端点默认 qwen-plus，其余 gpt-4o-mini）。</li>
 * </ul>
 *
 * <p>OpenAI 官方自动装配类已在 application.yml 的 {@code spring.autoconfigure.exclude} 中排除，
 * 不会出现第二个 ChatModel Bean，也不需要 {@code spring.ai.openai.*} 配置。</p>
 */
@Configuration
public class MallAiModelConfig {

	public static final String ENV_API_KEY = "OPENAI_API_KEY";

	public static final String ENV_BASE_URL = "OPENAI_BASE_URL";

	public static final String ENV_MODEL_NAME = "OPENAI_MODEL_NAME";

	private static final String DEFAULT_BASE_URL = "https://api.openai.com";

	private static final String DEFAULT_COMPLETIONS_PATH = "/v1/chat/completions";

	private static final String V1_COMPLETIONS_PATH = "/chat/completions";

	private final Environment env;

	public MallAiModelConfig(Environment env) {
		this.env = env;
	}

	@Bean
	@Conditional(OnOpenAiKeyCondition.class)
	@ConditionalOnProperty(prefix = "fci.omp.ai", name = "enabled", havingValue = "true", matchIfMissing = true)
	public OpenAiChatModel mallAiChatModel() {
		String apiKey = env.getProperty(ENV_API_KEY, "").trim();
		String baseUrl = normalizeBaseUrl(env.getProperty(ENV_BASE_URL));
		String completionsPath = baseUrl.endsWith("/v1") ? V1_COMPLETIONS_PATH : DEFAULT_COMPLETIONS_PATH;
		OpenAiApi api = OpenAiApi.builder()
			.baseUrl(baseUrl)
			.apiKey(apiKey)
			.completionsPath(completionsPath)
			.build();
		OpenAiChatOptions options = OpenAiChatOptions.builder()
			.model(resolveModelName())
			.temperature(0.4d)
			.build();
		return OpenAiChatModel.builder().openAiApi(api).defaultOptions(options).build();
	}

	/** 环境变量里是否配置了 API Key（不含任何默认值）。 */
	public boolean apiKeyPresent() {
		return StringUtils.hasText(env.getProperty(ENV_API_KEY));
	}

	/** 生效的模型名：优先 OPENAI_MODEL_NAME，未设置时按端点兜底。 */
	public String resolveModelName() {
		String configured = env.getProperty(ENV_MODEL_NAME);
		if (StringUtils.hasText(configured)) {
			return configured.trim();
		}
		String base = normalizeBaseUrl(env.getProperty(ENV_BASE_URL));
		if (base.contains("aliyuncs.com") || base.contains("dashscope")) {
			return "qwen-plus";
		}
		return "gpt-4o-mini";
	}

	static String normalizeBaseUrl(String raw) {
		if (!StringUtils.hasText(raw)) {
			return DEFAULT_BASE_URL;
		}
		String s = raw.trim();
		while (s.endsWith("/")) {
			s = s.substring(0, s.length() - 1);
		}
		return s;
	}

}