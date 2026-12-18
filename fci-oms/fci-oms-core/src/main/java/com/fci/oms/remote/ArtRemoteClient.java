package com.fci.oms.remote;

import com.fci.art.api.PriceCalcResultVO;
import com.fci.art.api.RemoteArtService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 商品域内部调用封装（下单计价复核）。
 *
 * @author fci
 */
@Component
@RequiredArgsConstructor
public class ArtRemoteClient {

	private final RemoteArtService remoteArtService;

	public PriceCalcResultVO calcPrice(Long skuId, Long storeId, BigDecimal qty, Long memberId) {
		return RemoteCallSupport.unwrap(remoteArtService.calcPrice(skuId, storeId, qty, memberId), "商品计价");
	}

}