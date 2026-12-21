package com.fci.art.repository;

import com.fci.art.entity.TArtComboItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ArtComboItemRepository extends JpaRepository<TArtComboItem, Long> {

	List<TArtComboItem> findByComboIdAndIsDeletedOrderByIdAsc(Long comboId, Integer isDeleted);

	@Modifying
	@Query("delete from TArtComboItem i where i.comboId = :comboId")
	void deleteByComboId(@Param("comboId") Long comboId);

}