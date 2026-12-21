package com.fci.art.service.impl;

import com.fci.art.dto.RecipeDtos.RecipeItemCmd;
import com.fci.art.dto.RecipeDtos.RecipeItemVO;
import com.fci.art.dto.RecipeDtos.RecipeSaveCmd;
import com.fci.art.dto.RecipeDtos.RecipeVO;
import com.fci.art.entity.TArtRecipe;
import com.fci.art.entity.TArtRecipeItem;
import com.fci.art.repository.ArtRecipeItemRepository;
import com.fci.art.repository.ArtRecipeRepository;
import com.fci.art.repository.SkuRepository;
import com.fci.art.service.RecipeService;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 果切加工配方实现（PROD-007）：配方头 + 原料明细（占比/损耗率），整体替换式更新。
 *
 * <p>校验：产出 SKU 与各原料 SKU 必须存在；原料占比落在 [0,1] 且合计≈1（容差 0.01）。</p>
 */
@Service
@RequiredArgsConstructor
public class RecipeServiceImpl implements RecipeService {

	private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

	private static final int STATUS_ENABLED = 1;

	private static final BigDecimal ONE = BigDecimal.ONE;

	private final ArtRecipeRepository recipeRepository;

	private final ArtRecipeItemRepository itemRepository;

	private final SkuRepository skuRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long save(RecipeSaveCmd cmd) {
		if (!skuRepository.existsById(cmd.getOutputSkuId())) {
			throw new BizException(ErrorCode.COMMON_404, "产出加工品SKU不存在：" + cmd.getOutputSkuId());
		}
		validateItems(cmd.getItems());
		TArtRecipe recipe;
		if (cmd.getId() == null) {
			recipe = new TArtRecipe();
			String recipeNo = cmd.getRecipeNo() != null && !cmd.getRecipeNo().isBlank() ? cmd.getRecipeNo().trim()
					: genRecipeNo();
			recipeRepository.findByRecipeNo(recipeNo).ifPresent(existing -> {
				throw new BizException(ErrorCode.COMMON_400, "配方编号已存在：" + recipeNo);
			});
			recipe.setRecipeNo(recipeNo);
			recipe.setIsDeleted(0);
		}
		else {
			recipe = recipeRepository.findById(cmd.getId())
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "配方不存在"));
		}
		recipe.setOutputSkuId(cmd.getOutputSkuId());
		recipe.setRecipeName(cmd.getRecipeName());
		recipe.setLossRate(cmd.getLossRate() == null ? BigDecimal.ZERO : cmd.getLossRate());
		recipe.setStatus(cmd.getStatus() == null ? STATUS_ENABLED : cmd.getStatus());
		recipe.setRemark(cmd.getRemark());
		recipeRepository.save(recipe);

		itemRepository.deleteByRecipeId(recipe.getId());
		for (RecipeItemCmd itemCmd : cmd.getItems()) {
			if (!skuRepository.existsById(itemCmd.getMaterialSkuId())) {
				throw new BizException(ErrorCode.COMMON_404, "原料SKU不存在：" + itemCmd.getMaterialSkuId());
			}
			TArtRecipeItem item = new TArtRecipeItem();
			item.setRecipeId(recipe.getId());
			item.setMaterialSkuId(itemCmd.getMaterialSkuId());
			item.setRatio(itemCmd.getRatio());
			item.setLossRate(itemCmd.getLossRate() == null ? BigDecimal.ZERO : itemCmd.getLossRate());
			item.setRemark(itemCmd.getRemark());
			item.setIsDeleted(0);
			itemRepository.save(item);
		}
		return recipe.getId();
	}

	@Override
	public RecipeVO getById(Long id) {
		return toVO(recipeRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "配方不存在")));
	}

	@Override
	public List<RecipeVO> listByOutputSku(Long outputSkuId) {
		return recipeRepository.findByOutputSkuIdAndIsDeletedOrderByIdDesc(outputSkuId, 0).stream()
			.map(this::toVO).toList();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void disable(Long id) {
		TArtRecipe recipe = recipeRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "配方不存在"));
		recipe.setStatus(0);
		recipeRepository.save(recipe);
	}

	private void validateItems(List<RecipeItemCmd> items) {
		BigDecimal sum = BigDecimal.ZERO;
		for (RecipeItemCmd item : items) {
			BigDecimal ratio = item.getRatio();
			if (ratio == null || ratio.signum() < 0 || ratio.compareTo(ONE) > 0) {
				throw new BizException(ErrorCode.COMMON_400, "原料占比必须在 0~1 之间");
			}
			if (item.getLossRate() != null && (item.getLossRate().signum() < 0 || item.getLossRate().compareTo(ONE) > 0)) {
				throw new BizException(ErrorCode.COMMON_400, "原料损耗率必须在 0~1 之间");
			}
			sum = sum.add(ratio);
		}
		if (sum.subtract(ONE).abs().compareTo(new BigDecimal("0.01")) > 0) {
			throw new BizException(ErrorCode.COMMON_400, "原料占比合计应约等于1，当前合计=" + sum);
		}
	}

	private String genRecipeNo() {
		return "RC" + LocalDateTime.now().format(NO_FMT) + String.format("%03d",
				ThreadLocalRandom.current().nextInt(1000));
	}

	private RecipeVO toVO(TArtRecipe recipe) {
		RecipeVO vo = new RecipeVO();
		vo.setId(recipe.getId());
		vo.setRecipeNo(recipe.getRecipeNo());
		vo.setOutputSkuId(recipe.getOutputSkuId());
		vo.setRecipeName(recipe.getRecipeName());
		vo.setLossRate(recipe.getLossRate());
		vo.setStatus(recipe.getStatus());
		vo.setRemark(recipe.getRemark());
		vo.setCreateTime(recipe.getCreateTime());
		vo.setUpdateTime(recipe.getUpdateTime());
		vo.setItems(itemRepository.findByRecipeIdAndIsDeletedOrderByIdAsc(recipe.getId(), 0).stream()
			.map(item -> {
				RecipeItemVO iv = new RecipeItemVO();
				iv.setMaterialSkuId(item.getMaterialSkuId());
				iv.setRatio(item.getRatio());
				iv.setLossRate(item.getLossRate());
				iv.setRemark(item.getRemark());
				return iv;
			}).toList());
		return vo;
	}

}