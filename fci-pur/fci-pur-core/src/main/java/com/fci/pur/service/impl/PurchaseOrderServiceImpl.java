package com.fci.pur.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.art.api.RemoteArtService;
import com.fci.art.api.SkuInfoVO;
import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.employee.api.service.RemoteEmployeeService;
import com.fci.pur.constant.PurConstants;
import com.fci.pur.dto.cmd.PoCreateCmd;
import com.fci.pur.dto.cmd.PoItemCmd;
import com.fci.pur.dto.vo.PoItemVO;
import com.fci.pur.dto.vo.PurchaseOrderVO;
import com.fci.pur.entity.TGoodsReceipt;
import com.fci.pur.entity.TPurchaseOrder;
import com.fci.pur.entity.TPurchaseOrderItem;
import com.fci.pur.entity.TSupplier;
import com.fci.pur.repository.GoodsReceiptRepository;
import com.fci.pur.repository.PurchaseOrderItemRepository;
import com.fci.pur.repository.PurchaseOrderRepository;
import com.fci.pur.repository.SupplierRepository;
import com.fci.pur.security.OperatorContext;
import com.fci.pur.service.PurchaseOrderService;
import com.fci.stk.api.InventoryItem;
import com.fci.stk.api.ReplenishFactor;
import com.fci.stk.api.RemoteStkBatchService;
import com.fci.store.api.dto.StoreBrief;
import com.fci.store.api.service.RemoteStoreService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 采购订单实现（REQ-SCM-003、BR-07、BR-09、UC-PUR-003）。
 *
 * @author fci
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PurchaseOrderServiceImpl implements PurchaseOrderService {

	private static final DateTimeFormatter PO_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

	private static final int REPLENISH_COVER_DAYS = 3;

	private final PurchaseOrderRepository purchaseOrderRepository;

	private final PurchaseOrderItemRepository purchaseOrderItemRepository;

	private final SupplierRepository supplierRepository;

	private final GoodsReceiptRepository goodsReceiptRepository;

	private final RemoteStoreService remoteStoreService;

	private final RemoteStkBatchService remoteStkBatchService;

	private final RemoteArtService remoteArtService;

	private final RemoteEmployeeService remoteEmployeeService;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public String create(PoCreateCmd cmd) {
		// BR-09：供应商须合作中、审核通过且主体资质未过期（PUR_001）
		TSupplier supplier = supplierRepository.findBySupplierCode(cmd.getSupplierCode())
			.orElseThrow(() -> new BizException(PurConstants.ERR_SUPPLIER_NOT_ORDERABLE, "供应商不存在"));
		if (supplier.getCoopStatus() != PurConstants.SUPPLIER_COOP_ACTIVE
				|| supplier.getAuditStatus() != PurConstants.SUPPLIER_AUDIT_PASS) {
			throw new BizException(PurConstants.ERR_SUPPLIER_NOT_ORDERABLE, "供应商不可下单（暂停合作或未过审核）");
		}
		LocalDate today = LocalDate.now();
		if (supplier.getQualificationExpireDate() != null
				&& supplier.getQualificationExpireDate().isBefore(today)) {
			throw new BizException(PurConstants.ERR_SUPPLIER_NOT_ORDERABLE, "供应商主体资质已过期，禁止下单");
		}

		// BR-08 明细合计（含税）
		BigDecimal totalAmount = BigDecimal.ZERO;
		BigDecimal taxAmount = BigDecimal.ZERO;
		for (PoItemCmd item : cmd.getItems()) {
			// 跨域（ART）：校验 skuId 存在且在售，失败降级不阻断下单
			checkSku(item.getSkuId());
			BigDecimal amount = item.getAmount();
			if (amount == null) {
				amount = item.getPurchaseQty().multiply(item.getTaxPrice());
			}
			item.setAmount(amount);
			totalAmount = totalAmount.add(amount);
			if (item.getNoTaxPrice() != null) {
				taxAmount = taxAmount.add(amount.subtract(item.getPurchaseQty().multiply(item.getNoTaxPrice())));
			}
		}

		// BR-07：金额超授权额度须先审批（PUR_002）。订单携带超额审批单时，向员工域审批中心
		// 校验结论：未通过则拒绝下单；跨域不可达时降级放行（仅告警，不阻断下单）。
		Long approvalId = cmd.getApprovalId();
		if (approvalId != null) {
			try {
				ApiResult<Boolean> approvalResp = remoteEmployeeService.checkApproved(String.valueOf(approvalId));
				if (approvalResp != null && Boolean.FALSE.equals(approvalResp.getData())) {
					throw new BizException(PurConstants.ERR_APPROVAL_REQUIRED, "审批未通过，禁止下单");
				}
				if (approvalResp == null || approvalResp.getData() == null) {
					log.warn("下单审批校验：审批单 approvalId={} 无返回，降级继续", approvalId);
				}
			}
			catch (BizException e) {
				throw e;
			}
			catch (Exception e) {
				log.warn("下单审批校验调用员工域失败 approvalId={}，降级继续：{}", approvalId, e.getMessage());
			}
		}
		// R2：校验收货门店存在（PUR_004）
		ApiResult<StoreBrief> storeResp = remoteStoreService.brief(cmd.getStoreId());
		if (storeResp == null || storeResp.getData() == null) {
			throw new BizException("PUR_004", "收货门店不存在");
		}
		Long creatorEmpId = OperatorContext.currentEmpId();
		if (creatorEmpId == null) {
			throw new BizException(ErrorCode.COMMON_401, "未登录，无法确定创建人");
		}

		TPurchaseOrder order = new TPurchaseOrder();
		order.setPoNo(nextPoNo());
		order.setSupplierId(supplier.getId());
		order.setStoreId(cmd.getStoreId());
		order.setOrderType(
				cmd.getOrderType() == null ? PurConstants.PO_TYPE_CENTER : cmd.getOrderType().byteValue());

		order.setSuggestSource(cmd.getSuggestSource());
		order.setExpectArriveDate(cmd.getExpectArriveDate());
		order.setArriveWindow(cmd.getArriveWindow());
		order.setTotalAmount(totalAmount);
		order.setTaxAmount(taxAmount);
		order.setFreightAmount(cmd.getFreightAmount() == null ? BigDecimal.ZERO : cmd.getFreightAmount());
		order.setArrivedAmount(BigDecimal.ZERO);
		order.setCreditDays(supplier.getCreditDays());
		order.setApprovalId(cmd.getApprovalId());
		order.setCreatorEmpId(creatorEmpId);
		order.setStatus(PurConstants.PO_DRAFT);
		LocalDateTime now = LocalDateTime.now();
		order.setCreateTime(now);
		order.setUpdateTime(now);
		order.setIsDeleted(0);
		purchaseOrderRepository.save(order);

		List<TPurchaseOrderItem> items = new ArrayList<>();
		for (PoItemCmd itemCmd : cmd.getItems()) {
			TPurchaseOrderItem item = new TPurchaseOrderItem();
			item.setPoId(order.getId());
			item.setSkuId(itemCmd.getSkuId());
			item.setGradeRequired(itemCmd.getGradeRequired());
			item.setPurchaseQty(itemCmd.getPurchaseQty());
			item.setTaxPrice(itemCmd.getTaxPrice());
			item.setNoTaxPrice(itemCmd.getNoTaxPrice());
			item.setAmount(itemCmd.getAmount());
			item.setArrivedQty(BigDecimal.ZERO);
			item.setRejectedQty(BigDecimal.ZERO);
			item.setCreateTime(now);
			item.setUpdateTime(now);
			item.setIsDeleted(0);
			items.add(item);
		}
		purchaseOrderItemRepository.saveAll(items);
		return order.getPoNo();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void release(String poNo) {
		TPurchaseOrder order = requirePo(poNo);
		if (order.getStatus() != PurConstants.PO_DRAFT && order.getStatus() != PurConstants.PO_PENDING_APPROVAL) {
			throw new BizException(ErrorCode.COMMON_409, "当前状态不允许下达：" + order.getStatus());
		}
		order.setStatus(PurConstants.PO_RELEASED);
		order.setUpdateTime(LocalDateTime.now());
		purchaseOrderRepository.save(order);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void close(String poNo, String reason) {
		TPurchaseOrder order = requirePo(poNo);
		// PUR_006：存在未完结验收单不得关闭
		boolean hasPendingReceipt = goodsReceiptRepository.findByPoId(poIdOf(order), PageRequest.of(0, 1))
			.stream()
			.anyMatch(r -> r.getStatus() == PurConstants.RECEIPT_PENDING);
		if (hasPendingReceipt) {
			throw new BizException(PurConstants.ERR_UNFINISHED_RECEIPT, "存在未完结验收单，不得关闭");
		}
		order.setStatus(PurConstants.PO_CLOSED);
		order.setCancelReason(reason);
		order.setUpdateTime(LocalDateTime.now());
		purchaseOrderRepository.save(order);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void voidPo(String poNo, String reason) {
		TPurchaseOrder order = requirePo(poNo);
		if (order.getStatus() != PurConstants.PO_DRAFT && order.getStatus() != PurConstants.PO_PENDING_APPROVAL) {
			throw new BizException(ErrorCode.COMMON_409, "仅草稿或待审批状态可作废");
		}
		order.setStatus(PurConstants.PO_VOIDED);
		order.setCancelReason(reason);
		order.setUpdateTime(LocalDateTime.now());
		purchaseOrderRepository.save(order);
	}

	@Override
	public PurchaseOrderVO getByPoNo(String poNo) {
		TPurchaseOrder order = requirePo(poNo);
		return toVO(order);
	}

	@Override
	public PageResult<PurchaseOrderVO> list(Byte status, Long storeId, Long supplierId, int page, int size) {
		PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.max(size, 1),
				Sort.by(Sort.Direction.DESC, "createTime"));
		Page<TPurchaseOrder> data;
		if (supplierId != null) {
			data = purchaseOrderRepository.findBySupplierId(supplierId, pageRequest);
		}
		else if (storeId != null) {
			data = purchaseOrderRepository.findByStoreId(storeId, pageRequest);
		}
		else if (status != null) {
			data = purchaseOrderRepository.findByStatus(status, pageRequest);
		}
		else {
			data = purchaseOrderRepository.findAll(pageRequest);
		}
		Page<PurchaseOrderVO> mapped = data.map(this::toVO);
		return PageResult.of(mapped.getContent(), mapped.getTotalElements(), mapped.getNumber() + 1, mapped.getSize());
	}

	@Override
	public List<String> suggestReplenish(Long storeId) {
		if (storeId == null) {
			throw new BizException(ErrorCode.COMMON_400, "门店ID不能为空");
		}
		List<ReplenishFactor> factors;
		try {
			ApiResult<List<ReplenishFactor>> factorResp = remoteStkBatchService.replenishFactors(storeId);
			factors = factorResp == null ? null : factorResp.getData();
		}
		catch (Exception e) {
			log.warn("获取补货因子失败，降级按在库/安全库存估算 storeId={}：{}", storeId, e.getMessage());
			factors = null;
		}
		if (factors == null || factors.isEmpty()) {
			return fallbackSuggest(storeId);
		}
		List<String> suggestions = new ArrayList<>();
		for (ReplenishFactor f : factors) {
			if (f == null) {
				continue;
			}
			BigDecimal available = nvl(f.getAvailableQty());
			BigDecimal safety = nvl(f.getSafetyQty());
			BigDecimal nearExpiry = nvl(f.getNearExpiryQty());
			BigDecimal sales7 = nvl(f.getRecentSalesQty());
			BigDecimal dailyAvg = sales7.divide(BigDecimal.valueOf(7), 3, RoundingMode.HALF_UP);
			BigDecimal target = safety.add(dailyAvg.multiply(BigDecimal.valueOf(REPLENISH_COVER_DAYS)))
				.setScale(3, RoundingMode.HALF_UP);
			BigDecimal effectiveAvail = available.subtract(nearExpiry);
			BigDecimal suggest = target.subtract(effectiveAvail).setScale(3, RoundingMode.HALF_UP);
			if (suggest.signum() > 0) {
				suggestions.add(String.format(
					"skuId=%d|建议补货=%skg|在库可用=%s|安全库存=%s|近效期可售=%s|近7日销量=%s|依据:安全库存+近销日均×%d天覆盖−可用+近效期缺口(天气/活动系数暂缺)",
					f.getSkuId(), suggest, available, safety, nearExpiry, sales7, REPLENISH_COVER_DAYS));
			}
		}
		return suggestions;
	}

	private List<String> fallbackSuggest(Long storeId) {
		ApiResult<List<InventoryItem>> invResult = remoteStkBatchService.listByStore(storeId);
		List<InventoryItem> inv = invResult == null ? null : invResult.getData();
		if (inv == null) {
			return List.of();
		}
		List<String> suggestions = new ArrayList<>();
		for (InventoryItem item : inv) {
			if (item == null || item.availableQty() == null || item.safetyQty() == null) {
				continue;
			}
			BigDecimal gap = item.safetyQty().subtract(item.availableQty());
			if (gap.signum() > 0) {
				suggestions.add(String.format(
					"skuId=%d|建议补货=%skg|在库可用=%s|安全库存=%s|依据:安全库存缺口(销量/效期因子暂不可达)",
					item.skuId(), gap.setScale(3, RoundingMode.HALF_UP), item.availableQty(), item.safetyQty()));
			}
		}
		return suggestions;
	}

	private BigDecimal nvl(BigDecimal value) {
		return value == null ? BigDecimal.ZERO : value;
	}

	private TPurchaseOrder requirePo(String poNo) {
		if (StrUtil.isBlank(poNo)) {
			throw new BizException(ErrorCode.COMMON_400, "采购单号不能为空");
		}
		return purchaseOrderRepository.findByPoNo(poNo)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "采购单不存在：" + poNo));
	}

	private void checkSku(Long skuId) {
		try {
			ApiResult<SkuInfoVO> resp = remoteArtService.getSku(skuId);
			SkuInfoVO sku = resp == null ? null : resp.getData();
			if (sku == null) {
				log.warn("下单 SKU 校验：商品域未找到 skuId={}，降级继续", skuId);
			}
			else if (sku.getStatus() != null && sku.getStatus() != 1 && sku.getStatus() != 2) {
				log.warn("下单 SKU 校验：skuId={} 状态={} 非在库/在售，降级继续", skuId, sku.getStatus());
			}
		}
		catch (Exception e) {
			log.warn("下单 SKU 校验调用商品域失败 skuId={}，降级继续：{}", skuId, e.getMessage());
		}
	}

	private Long poIdOf(TPurchaseOrder order) {
		return order.getId();
	}

	private String nextPoNo() {
		return "PO" + LocalDate.now().format(PO_NO_FMT) + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
	}

	private PurchaseOrderVO toVO(TPurchaseOrder order) {
		PurchaseOrderVO vo = new PurchaseOrderVO();
		vo.setId(order.getId());
		vo.setPoNo(order.getPoNo());
		vo.setSupplierId(order.getSupplierId());
		supplierRepository.findById(order.getSupplierId())
			.ifPresent(s -> vo.setSupplierName(s.getSupplierName()));
		vo.setStoreId(order.getStoreId());
		vo.setOrderType(order.getOrderType());
		vo.setSuggestSource(order.getSuggestSource());
		vo.setExpectArriveDate(order.getExpectArriveDate());
		vo.setArriveWindow(order.getArriveWindow());
		vo.setTotalAmount(order.getTotalAmount());
		vo.setTaxAmount(order.getTaxAmount());
		vo.setFreightAmount(order.getFreightAmount());
		vo.setArrivedAmount(order.getArrivedAmount());
		vo.setCreditDays(order.getCreditDays());
		vo.setApprovalId(order.getApprovalId());
		vo.setCreatorEmpId(order.getCreatorEmpId());
		vo.setStatus(order.getStatus());
		vo.setCancelReason(order.getCancelReason());
		vo.setItems(purchaseOrderItemRepository.findByPoId(order.getId()).stream().map(this::toItemVO).toList());
		vo.setCreateTime(order.getCreateTime());
		return vo;
	}

	private PoItemVO toItemVO(TPurchaseOrderItem item) {
		PoItemVO vo = new PoItemVO();
		vo.setId(item.getId());
		vo.setSkuId(item.getSkuId());
		vo.setGradeRequired(item.getGradeRequired());
		vo.setPurchaseQty(item.getPurchaseQty());
		vo.setTaxPrice(item.getTaxPrice());
		vo.setNoTaxPrice(item.getNoTaxPrice());
		vo.setAmount(item.getAmount());
		vo.setArrivedQty(item.getArrivedQty());
		vo.setRejectedQty(item.getRejectedQty());
		vo.setLastArriveTime(item.getLastArriveTime());
		return vo;
	}

}