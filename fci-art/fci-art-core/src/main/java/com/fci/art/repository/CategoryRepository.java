package com.fci.art.repository;

import com.fci.art.entity.TCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<TCategory, Long> {

	Optional<TCategory> findByCategoryCode(String categoryCode);

	List<TCategory> findByParentId(Long parentId);

	List<TCategory> findByCategoryNameContaining(String keyword);

	boolean existsByParentId(Long parentId);

}
