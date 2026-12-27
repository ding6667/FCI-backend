package com.fci.omp.ai;

import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.util.StringUtils;

/**
 * 仅当环境变量 {@code OPENAI_API_KEY} 非空时，才装配 AI 模型 Bean。
 */
public class OnOpenAiKeyCondition implements Condition {

	@Override
	public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
		String key = context.getEnvironment().getProperty(MallAiModelConfig.ENV_API_KEY);
		return StringUtils.hasText(key);
	}

}