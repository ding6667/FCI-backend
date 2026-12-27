package com.fci.omp.controller;

import com.fci.common.api.ApiResult;
import com.fci.omp.dto.mall.MallDtos.CartAddCmd;
import com.fci.omp.dto.mall.MallDtos.CartAddVO;
import com.fci.omp.dto.mall.MallDtos.CartUpdateCmd;
import com.fci.omp.dto.mall.MallDtos.CartVO;
import com.fci.omp.service.MallCartService;
import com.fci.security.web.CurrentMemberResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 顾客端购物袋接口（O4–O7），网关 /api/omp/m/cart/**。
 */
@RestController
@RequestMapping("/m/cart")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('MALL_MEMBER')")
@Tag(name = "顾客端-购物袋")
public class OmpMallCartController {

	private final MallCartService cartService;

	private final CurrentMemberResolver currentMember;

	@GetMapping
	@Operation(summary = "O4 查询购物袋（按门店分组）")
	public ApiResult<CartVO> cart() {
		return ApiResult.ok(cartService.cart(currentMember.requireId()));
	}

	@PostMapping("/items")
	@Operation(summary = "O5 加入购物袋（同 SKU 累加，标品上限 9，散称固定 1kg）")
	public ApiResult<CartAddVO> add(@RequestBody CartAddCmd cmd) {
		return ApiResult.ok(cartService.add(currentMember.requireId(), cmd));
	}

	@PutMapping("/items/{itemId}")
	@Operation(summary = "O6 修改购物袋数量（标品 1–9）")
	public ApiResult<Void> update(@PathVariable Long itemId, @RequestBody CartUpdateCmd cmd) {
		cartService.updateQty(currentMember.requireId(), itemId, cmd == null ? null : cmd.getQty());
		return ApiResult.ok();
	}

	@DeleteMapping("/items/{itemId}")
	@Operation(summary = "O7 移除购物袋条目")
	public ApiResult<Void> remove(@PathVariable Long itemId) {
		cartService.remove(currentMember.requireId(), itemId);
		return ApiResult.ok();
	}

}