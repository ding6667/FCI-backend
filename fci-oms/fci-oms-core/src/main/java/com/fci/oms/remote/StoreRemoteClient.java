package com.fci.oms.remote;

import com.fci.store.api.dto.StoreBrief;
import com.fci.store.api.service.RemoteStoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 门店域内部调用封装（下单前门店校验）。
 *
 * @author fci
 */
@Component
@RequiredArgsConstructor
public class StoreRemoteClient {

	private final RemoteStoreService remoteStoreService;

	public StoreBrief brief(Long storeId) {
		return RemoteCallSupport.unwrap(remoteStoreService.brief(storeId), "门店校验");
	}

}