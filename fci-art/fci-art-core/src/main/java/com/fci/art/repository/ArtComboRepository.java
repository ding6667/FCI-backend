package com.fci.art.repository;

import com.fci.art.entity.TArtCombo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ArtComboRepository extends JpaRepository<TArtCombo, Long> {

	Optional<TArtCombo> findByComboNo(String comboNo);

	List<TArtCombo> findByComboSkuIdAndIsDeletedOrderByIdDesc(Long comboSkuId, Integer isDeleted);

}