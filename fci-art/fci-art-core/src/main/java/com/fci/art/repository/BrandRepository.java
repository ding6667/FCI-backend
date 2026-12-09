package com.fci.art.repository;

import com.fci.art.entity.TBrand;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BrandRepository extends JpaRepository<TBrand, Long> {

	Optional<TBrand> findByBrandName(String brandName);

	List<TBrand> findByBrandNameContaining(String keyword);

	List<TBrand> findByStatus(Byte status);

}
