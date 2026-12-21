package com.fci.art.repository;

import com.fci.art.entity.TArtRecipe;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ArtRecipeRepository extends JpaRepository<TArtRecipe, Long> {

	Optional<TArtRecipe> findByRecipeNo(String recipeNo);

	List<TArtRecipe> findByOutputSkuIdAndIsDeletedOrderByIdDesc(Long outputSkuId, Integer isDeleted);

}