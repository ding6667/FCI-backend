package com.fci.stk.api;

import com.fci.common.api.ApiResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * 库存域锁定/扣减/释放内部契约（供 fci-oms 下单锁库、支付扣减、取消/超时释放消费）。
 *
 * <p>
 * 方法级完整路径与 {@code InnerStkController} 的 /inner/stk/** 端点保持一致；
 * 内部签名由 {@link StkFeignInnerConfig} 挂载。直连调试时可配置 {@code fci.stk.base-url}。
 * </p>
 *
 * @author fci
 */
@FeignClient(contextId = "remoteStkInventory", name = "fci-stk",
		url = "${fci.stk.base-url:http://localhost:9200}",
		configuration = StkFeignInnerConfig.class)
public interface RemoteInventoryService {

	/**
	 * 锁定库存（BR-03 防超卖、BR-11 近效期分摊），返回逐批锁定回执。
	 */
	@PostMapping("/inner/stk/batches/lock")
	ApiResult<List<LockResult>> lockBatch(@RequestBody StkLockCmd cmd);

	/**
	 * 扣减库存（订单已支付，锁定结转为已扣减）。
	 */
	@PostMapping("/inner/stk/inventory/deduct")
	ApiResult<Void> deductInventory(@RequestBody StkDeductCmd cmd);

	/**
	 * 按订单整单释放库存（取消/超时），返回释放的锁定记录行数。
	 */
	@PostMapping("/inner/stk/inventory/release")
	ApiResult<Integer> releaseByOrder(@RequestBody StkReleaseCmd cmd);

}