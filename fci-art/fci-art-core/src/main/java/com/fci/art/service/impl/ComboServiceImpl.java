package com.fci.art.service.impl;

import com.fci.art.dto.ComboDtos.ComboItemCmd;
import com.fci.art.dto.ComboDtos.ComboItemVO;
import com.fci.art.dto.ComboDtos.ComboSaveCmd;
import com.fci.art.dto.ComboDtos.ComboSplitItemVO;
import com.fci.art.dto.ComboDtos.ComboSplitVO;
import com.fci.art.dto.ComboDtos.ComboVO;
import com.fci.art.entity.TArtCombo;
import com.fci.art.entity.TArtComboItem;
import com.fci.art.entity.TSku;
import com.fci.art.repository.ArtComboItemRepository;
import com.fci.art.repository.ArtComboRepository;
import com.fci.art.repository.SkuRepository;
import com.fci.art.service.ComboService;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 礼盒组合与拆价实现（PROD-007）。
 *
 * <p>拆价规则：BY_PRICE-按（SKU单价×数量）占比分摊；BY_QTY-按数量占比分摊；FIXED-按明细固定额。
 * 分摊按分四舍五入并将尾差调整到最后一个明细，保证合计等于礼盒总价（FIXED 除外）。</p>
 */
@Service
@RequiredArgsConstructor
public class ComboServiceImpl implements ComboService {

	private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

	private static final String RULE_BY_PRICE = "BY_PRICE";

	private static final String RULE_BY_QTY = "BY_QTY";

	private static final String RULE_FIXED = "FIXED";

	private static final Set<String> VALID_RULES = Set.of(RULE_BY_PRICE, RULE_BY_QTY, RULE_FIXED);

	private static final int STATUS_ENABLED = 1;

	private final ArtComboRepository comboRepository;

	private final ArtComboItemRepository comboItemRepository;

	private final SkuRepository skuRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long save(ComboSaveCmd cmd) {
		String rule = cmd.getSplitRule() == null ? null : cmd.getSplitRule().trim().toUpperCase();
		if (rule == null || !VALID_RULES.contains(rule)) {
			throw new BizException(ErrorCode.COMMON_400, "拆价规则非法（BY_PRICE/BY_QTY/FIXED）");
		}
		if (!skuRepository.existsById(cmd.getComboSkuId())) {
			throw new BizException(ErrorCode.COMMON_404, "礼盒组合SKU不存在：" + cmd.getComboSkuId());
		}
		TArtCombo combo;
		if (cmd.getId() == null) {
			combo = new TArtCombo();
			String comboNo = cmd.getComboNo() != null && !cmd.getComboNo().isBlank() ? cmd.getComboNo().trim()
					: genComboNo();
			comboRepository.findByComboNo(comboNo).ifPresent(existing -> {
				throw new BizException(ErrorCode.COMMON_400, "组合编号已存在：" + comboNo);
			});
			combo.setComboNo(comboNo);
			combo.setIsDeleted(0);
		}
		else {
			combo = comboRepository.findById(cmd.getId())
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "组合不存在"));
		}
		combo.setComboSkuId(cmd.getComboSkuId());
		combo.setComboName(cmd.getComboName());
		combo.setSplitRule(rule);
		combo.setStatus(cmd.getStatus() == null ? STATUS_ENABLED : cmd.getStatus());
		combo.setRemark(cmd.getRemark());
		comboRepository.save(combo);

		comboItemRepository.deleteByComboId(combo.getId());
		for (ComboItemCmd itemCmd : cmd.getItems()) {
			if (!skuRepository.existsById(itemCmd.getSkuId())) {
				throw new BizException(ErrorCode.COMMON_404, "组合内SKU不存在：" + itemCmd.getSkuId());
			}
			if (itemCmd.getQty() == null || itemCmd.getQty().signum() <= 0) {
				throw new BizException(ErrorCode.COMMON_400, "组合明细数量必须大于0");
			}
			TArtComboItem item = new TArtComboItem();
			item.setComboId(combo.getId());
			item.setSkuId(itemCmd.getSkuId());
			item.setQty(itemCmd.getQty());
			item.setFixedPrice(itemCmd.getFixedPrice());
			item.setIsDeleted(0);
			comboItemRepository.save(item);
		}
		return combo.getId();
	}

	@Override
	public ComboVO getById(Long id) {
		return toVO(comboRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "组合不存在")));
	}

	@Override
	public List<ComboVO> listByComboSku(Long comboSkuId) {
		return comboRepository.findByComboSkuIdAndIsDeletedOrderByIdDesc(comboSkuId, 0).stream().map(this::toVO)
			.toList();
	}

	@Override
	public ComboSplitVO splitPrice(Long id, BigDecimal totalPrice) {
		TArtCombo combo = comboRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "组合不存在"));
		List<TArtComboItem> items = comboItemRepository.findByComboIdAndIsDeletedOrderByIdAsc(id, 0);
		if (items.isEmpty()) {
			throw new BizException(ErrorCode.COMMON_400, "组合无明细，无法拆价");
		}
		BigDecimal total = totalPrice;
		if (total == null) {
			TSku comboSkus = skuRepository.findById(combo.getComboSkuId()).orElse(null);
			if (comboSkus == null || comboSkus.getPrice() == null) {
				throw new BizException(ErrorCode.COMMON_400, "礼盒总价缺失，且无法从组合SKU取价");
			}
			total = comboSkus.getPrice();
		}
		if (total.signum() < 0) {
			throw new BizException(ErrorCode.COMMON_400, "礼盒总价不能为负");
		}

		ComboSplitVO result = new ComboSplitVO();
		result.setComboSkuId(combo.getComboSkuId());
		result.setTotalPrice(total);
		result.setSplitRule(combo.getSplitRule());

		if (RULE_FIXED.equals(combo.getSplitRule())) {
			List<ComboSplitItemVO> fixedItems = new ArrayList<>();
			for (TArtComboItem item : items) {
				ComboSplitItemVO iv = new ComboSplitItemVO();
				iv.setSkuId(item.getSkuId());
				iv.setQty(item.getQty());
				iv.setWeight(BigDecimal.ZERO);
				iv.setAllocatedPrice(item.getFixedPrice() == null ? BigDecimal.ZERO : item.getFixedPrice());
				fixedItems.add(iv);
			}
			result.setItems(fixedItems);
			return result;
		}

		List<BigDecimal> weights = new ArrayList<>();
		BigDecimal totalWeight = BigDecimal.ZERO;
		for (TArtComboItem item : items) {
			BigDecimal weight;
			if (RULE_BY_QTY.equals(combo.getSplitRule())) {
				weight = item.getQty();
			}
			else {
				TSku sku = skuRepository.findById(item.getSkuId()).orElse(null);
				BigDecimal price = sku == null || sku.getPrice() == null ? BigDecimal.ZERO : sku.getPrice();
				weight = price.multiply(item.getQty());
			}
			weights.add(weight);
			totalWeight = totalWeight.add(weight);
		}
		if (totalWeight.signum() <= 0) {
			throw new BizException(ErrorCode.COMMON_400, "拆价权重为0，无法按比例拆分");
		}

		List<ComboSplitItemVO> splitItems = new ArrayList<>();
		BigDecimal remaining = total;
		for (int i = 0; i < items.size(); i++) {
			TArtComboItem item = items.get(i);
			BigDecimal allocated;
			if (i == items.size() - 1) {
				allocated = remaining.setScale(2, RoundingMode.HALF_UP);
			}
			else {
				allocated = total.multiply(weights.get(i)).divide(totalWeight, 2, RoundingMode.HALF_UP);
				remaining = remaining.subtract(allocated);
			}
			ComboSplitItemVO iv = new ComboSplitItemVO();
			iv.setSkuId(item.getSkuId());
			iv.setQty(item.getQty());
			iv.setWeight(weights.get(i).setScale(2, RoundingMode.HALF_UP));
			iv.setAllocatedPrice(allocated);
			splitItems.add(iv);
		}
		result.setItems(splitItems);
		return result;
	}

	private String genComboNo() {
		return "CB" + LocalDateTime.now().format(NO_FMT) + String.format("%03d",
				ThreadLocalRandom.current().nextInt(1000));
	}

	private ComboVO toVO(TArtCombo combo) {
		ComboVO vo = new ComboVO();
		vo.setId(combo.getId());
		vo.setComboNo(combo.getComboNo());
		vo.setComboSkuId(combo.getComboSkuId());
		vo.setComboName(combo.getComboName());
		vo.setSplitRule(combo.getSplitRule());
		vo.setStatus(combo.getStatus());
		vo.setRemark(combo.getRemark());
		vo.setCreateTime(combo.getCreateTime());
		vo.setItems(comboItemRepository.findByComboIdAndIsDeletedOrderByIdAsc(combo.getId(), 0).stream()
			.map(item -> {
				ComboItemVO iv = new ComboItemVO();
				iv.setSkuId(item.getSkuId());
				iv.setQty(item.getQty());
				iv.setFixedPrice(item.getFixedPrice());
				return iv;
			}).toList());
		return vo;
	}

}