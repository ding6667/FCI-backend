package com.fci.oms.remote;

import com.fci.stk.api.LockResult;
import com.fci.stk.api.RemoteInventoryService;
import com.fci.stk.api.StkDeductCmd;
import com.fci.stk.api.StkLockCmd;
import com.fci.stk.api.StkReleaseCmd;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 库存域内部调用封装（锁批、扣减、按单释放）。
 *
 * @author fci
 */
@Component
@RequiredArgsConstructor
public class StkRemoteClient {

	private final RemoteInventoryService remoteInventoryService;

	public List<LockResult> lockBatch(StkLockCmd cmd) {
		return RemoteCallSupport.unwrap(remoteInventoryService.lockBatch(cmd), "库存锁定");
	}

	public void deductInventory(StkDeductCmd cmd) {
		RemoteCallSupport.unwrap(remoteInventoryService.deductInventory(cmd), "库存扣减");
	}

	public Integer releaseByOrder(StkReleaseCmd cmd) {
		return RemoteCallSupport.unwrap(remoteInventoryService.releaseByOrder(cmd), "库存释放");
	}

}