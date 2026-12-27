package com.fci.omp.ai;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 问果 AI 对话请求体：{@code POST /m/ai/chat}。
 */
@Data
public class MallAiChatCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	/** 本次提问（必填，超长截断）。 */
	private String message;

	/** 前端持有的历史对话（仅取 role=user/assistant），服务端截取最近 N 条拼上下文。 */
	private List<HistoryItem> history;

	/** 可选：顾客当前选中的门店 ID，不传走默认门店。 */
	private Long storeId;

	@Data
	public static class HistoryItem implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		/** user / assistant */
		private String role;

		/** 纯文本内容（前端把富文本答案转成纯文本后回传）。 */
		private String content;

	}

}