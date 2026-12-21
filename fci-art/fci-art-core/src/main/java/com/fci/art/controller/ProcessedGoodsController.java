package com.fci.art.controller;

import com.fci.art.dto.RecipeDtos.RecipeSaveCmd;
import com.fci.art.dto.RecipeDtos.RecipeVO;
import com.fci.art.service.RecipeService;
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

import java.util.List;

/**
 * 加工品果切配方接口（PROD-007）。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/processed-goods")
@Tag(name = "加工品与果切配方")
public class ProcessedGoodsController {

	private final RecipeService recipeService;

	@PostMapping("/recipes")
	@PreAuthorize("hasAuthority('art:product:manage')")
	@Operation(summary = "新建或修改果切配方（原料占比合计≈1）")
	public ApiResult<Long> saveRecipe(@Valid @RequestBody RecipeSaveCmd cmd) {
		return ApiResult.ok(recipeService.save(cmd));
	}

	@GetMapping("/recipes/{id}")
	@PreAuthorize("hasAuthority('art:product:view')")
	@Operation(summary = "配方详情")
	public ApiResult<RecipeVO> getRecipe(@Parameter(description = "配方ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(recipeService.getById(id));
	}

	@GetMapping("/recipes")
	@PreAuthorize("hasAuthority('art:product:view')")
	@Operation(summary = "按产出加工品SKU列配方")
	public ApiResult<List<RecipeVO>> listRecipe(
			@Parameter(description = "产出加工品SKU ID", example = "101") @RequestParam Long outputSkuId) {
		return ApiResult.ok(recipeService.listByOutputSku(outputSkuId));
	}

	@PostMapping("/recipes/{id}/disable")
	@PreAuthorize("hasAuthority('art:product:manage')")
	@Operation(summary = "停用配方")
	public ApiResult<Void> disableRecipe(@Parameter(description = "配方ID", example = "1") @PathVariable Long id) {
		recipeService.disable(id);
		return ApiResult.ok();
	}

}