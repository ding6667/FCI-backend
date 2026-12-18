package com.fci.oms.remote;

import com.fci.omp.api.dto.MappingResult;
import com.fci.omp.api.dto.PlatformResolveCmd;
import com.fci.omp.api.service.RemoteOmpService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 平台运营域内部调用封装（平台来单映射解析）。
 *
 * @author fci
 */
@Component
@RequiredArgsConstructor
public class OmpRemoteClient {

	private final RemoteOmpService remoteOmpService;

	public MappingResult resolve(PlatformResolveCmd cmd) {
		return RemoteCallSupport.unwrap(remoteOmpService.resolve(cmd), "平台订单映射解析");
	}

}