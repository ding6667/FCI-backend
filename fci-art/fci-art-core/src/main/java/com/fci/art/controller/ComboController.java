package com.fci.art.controller;

import com.fci.art.dto.ComboDtos.ComboSaveCmd;
import com.fci.art.dto.ComboDtos.ComboSplitVO;
import com.fci.art.dto.ComboDtos.ComboVO;
import com.fci.art.service.ComboService;
import com.fci.common.api.ApiResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 * 礼盒组合与拆价接口（PROD-007）。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/combos")
@Tag(name = "礼盒组合与拆价")
public class ComboController {

	private final ComboService comboService;

	@PostMapping
	@PreAuthorize("hasAuthority('art:product:manage')")
	@Operation(summary = "新建或修改礼盒组合（含拆价规则与明细）")
	public ApiResult<Long> save(@Valid @RequestBody ComboSaveCmd cmd) {
		return ApiResult.ok(comboService.save(cmd));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('art:product:view')")
	@Operation(summary = "组合详情")
	public ApiResult<ComboVO> getById(@Parameter(description = "组合ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(comboService.getById(id));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('art:product:view')")
	@Operation(summary = "按礼盒组合SKU列组合")
	public ApiResult<List<ComboVO>> list(
			@Parameter(description = "礼盒组合SKU ID", example = "201") @RequestParam Long comboSkuId) {
		return ApiResult.ok(comboService.listByComboSku(comboSkuId));
	}

	@GetMapping("/{id}/split-price")
	@PreAuthorize("hasAuthority('art:product:view')")
	@Operation(summary = "按拆价规则把礼盒总价拆分到各明细（尾差归末项，合计=总价）")
	public ApiResult<ComboSplitVO> splitPrice(
			@Parameter(description = "组合ID", example = "1") @PathVariable Long id,
			@Parameter(description = "礼盒总价，空则取组合SKU标准售价", example = "199.00")
			@RequestParam(required = false) BigDecimal totalPrice) {
		return ApiResult.ok(comboService.splitPrice(id, totalPrice));
	}

}