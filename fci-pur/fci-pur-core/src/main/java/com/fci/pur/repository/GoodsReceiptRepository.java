package com.fci.pur.repository;

import com.fci.pur.entity.TGoodsReceipt;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface GoodsReceiptRepository extends JpaRepository<TGoodsReceipt, Long> {

	Optional<TGoodsReceipt> findByReceiptNo(String receiptNo);

	Page<TGoodsReceipt> findByPoId(Long poId, Pageable pageable);

	Page<TGoodsReceipt> findByStoreId(Long storeId, Pageable pageable);

	Page<TGoodsReceipt> findByStatus(Byte status, Pageable pageable);

	/** 供应商对账取数：按供应商与到货时间窗取验收单。 */
	List<TGoodsReceipt> findBySupplierIdAndArriveTimeBetween(Long supplierId, LocalDateTime start, LocalDateTime end);

}