package com.fci.oms.remote;

import com.fci.common.api.ApiResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;

/**
 * Feign 调用 {@link ApiResult} 解包：成功码取 data，失败码保留下游错误码转为业务异常。
 *
 * @author fci
 */
final class RemoteCallSupport {

	private RemoteCallSupport() {
	}

	static <T> T unwrap(ApiResult<T> result, String action) {
		if (result == null) {
			throw new BizException(ErrorCode.COMMON_500, action + "：下游无响应");
		}
		if (!ApiResult.SUCCESS_CODE.equals(result.getCode())) {
			throw new BizException(result.getCode(), action + "失败：" + result.getMessage());
		}
		return result.getData();
	}

}