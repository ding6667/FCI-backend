package com.fci.employee.api;

import com.fci.common.api.ApiResult;
import com.fci.employee.dto.InnerUserVO;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 员工域内部接口契约（cloud 形态），供 auth 装载员工身份，不对外暴露。
 *
 * <p>
 * 本服务不启用 {@code @EnableFeignClients}，该接口仅作为契约声明；auth 侧按同一路径自行定义客户端。
 * </p>
 *
 * @author employee-system
 */
@FeignClient(contextId = "remoteEmployeeService", name = "fci-employee", path = "/inner/employee")
public interface RemoteEmployeeService {

	/**
	 * 按账号装载员工身份，账号可为工号 / 登录名 / 手机号
	 * @param account 账号
	 * @return 成功返回 InnerUserVO；未命中返回 {@code data=null}
	 */
	@GetMapping("/load-user")
	ApiResult<InnerUserVO> loadUser(
			@Parameter(description = "账号：工号 / 登录名 / 手机号", example = "1001") @RequestParam("account") String account);

}