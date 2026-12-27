package com.fci.omp.ai;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 问果 AI（顾客端）配置项，前缀 {@code fci.omp.ai}。
 *
 * <p>OPENAI_API_KEY / OPENAI_BASE_URL / OPENAI_MODEL_NAME 只从环境变量读取（见 {@link MallAiModelConfig}），
 * 配置文件与代码中不出现任何密钥字面量。</p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "fci.omp.ai")
public class OmpAiProperties {

	/** 总开关（未配置 OPENAI_API_KEY 时即便为 true 也不可用，接口返回 unavailable）。 */
	private boolean enabled = true;

	/** 携带的历史消息条数上限（user/assistant 交替计）。 */
	private int maxHistoryMessages = 12;

	/** 单条历史消息最大字符数，超出截断。 */
	private int historyMessageMaxChars = 600;

	/** 单次提问最大字符数，超出截断。 */
	private int maxInputChars = 800;

	/** SSE 连接超时（秒）。 */
	private long timeoutSeconds = 90;

	/** 单次推荐卡最多返回商品数。 */
	private int maxRecoItems = 6;

}