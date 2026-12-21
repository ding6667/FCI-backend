package com.fci.art.repository;

import com.fci.art.entity.TArtRecipeItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ArtRecipeItemRepository extends JpaRepository<TArtRecipeItem, Long> {

	List<TArtRecipeItem> findByRecipeIdAndIsDeletedOrderByIdAsc(Long recipeId, Integer isDeleted);

	@Modifying
	@Query("delete from TArtRecipeItem i where i.recipeId = :recipeId")
	void deleteByRecipeId(@Param("recipeId") Long recipeId);

}