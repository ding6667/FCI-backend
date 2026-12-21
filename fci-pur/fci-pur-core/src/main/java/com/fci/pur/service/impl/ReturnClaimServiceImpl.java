package com.fci.pur.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.pur.dto.cmd.ReturnClaimCreateCmd;
import com.fci.pur.dto.vo.ReturnClaimVO;
import com.fci.pur.entity.TReturnClaim;
import com.fci.pur.entity.TSupplier;
import com.fci.pur.repository.ReturnClaimRepository;
import com.fci.pur.repository.SupplierRepository;
import com.fci.pur.service.ReturnClaimService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 退供索赔实现（SCM-007）。
 *
 * <p>
 * 评分回写：确认退供时按合计金额对供应商合作评分做扣减，扣减分值
 * scoreDelta = min(10.00, 合计金额/100)，从当前评分（缺省 100）中扣减并夹取到 [0,100]，
 * 属简单累计口径；后续可切换为按合格率/及时率加权。
 * </p>
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class ReturnClaimServiceImpl implements ReturnClaimService {

	private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

	private static final byte ST_PENDING = 0;

	private static final byte ST_CONFIRMED = 1;

	private static final BigDecimal MAX_PENALTY = new BigDecimal("10.00");

	private static final BigDecimal FULL_SCORE = new BigDecimal("100");

	private final ReturnClaimRepository returnClaimRepository;

	private final SupplierRepository supplierRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public ReturnClaimVO create(ReturnClaimCreateCmd cmd, String idempotencyKey) {
		if (StrUtil.isNotBlank(idempotencyKey)) {
			TReturnClaim existing = returnClaimRepository.findByIdempotencyKey(idempotencyKey).orElse(null);
			if (existing != null) {
				return toVO(existing);
			}
		}
		supplierRepository.findById(cmd.getSupplierId())
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "供应商不存在：" + cmd.getSupplierId()));
		BigDecimal deduction = cmd.getDeductionAmount() == null ? BigDecimal.ZERO : cmd.getDeductionAmount();
		BigDecimal claim = cmd.getClaimAmount() == null ? BigDecimal.ZERO : cmd.getClaimAmount();
		TReturnClaim entity = new TReturnClaim();
		entity.setReturnNo(nextNo());
		entity.setSupplierId(cmd.getSupplierId());
		entity.setReceiptId(cmd.getReceiptId());
		entity.setPoId(cmd.getPoId());
		entity.setBatchId(cmd.getBatchId());
		entity.setSkuId(cmd.getSkuId());
		entity.setReturnQty(cmd.getReturnQty());
		entity.setDeductionAmount(deduction);
		entity.setClaimAmount(claim);
		entity.setTotalAmount(deduction.add(claim).setScale(2, RoundingMode.HALF_UP));
		entity.setIssueType(cmd.getIssueType());
		entity.setReason(cmd.getReason());
		entity.setStatus(ST_PENDING);
		entity.setIdempotencyKey(idempotencyKey);
		returnClaimRepository.save(entity);
		return toVO(entity);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public ReturnClaimVO confirm(String returnNo) {
		TReturnClaim claim = returnClaimRepository.findByReturnNo(returnNo)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "退供单不存在：" + returnNo));
		if (claim.getStatus() == null || claim.getStatus() != ST_PENDING) {
			throw new BizException(ErrorCode.COMMON_409, "仅待确认的退供单可确认，当前状态：" + claim.getStatus());
		}
		BigDecimal delta = claim.getTotalAmount()
			.divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
			.min(MAX_PENALTY);

		TSupplier supplier = supplierRepository.findById(claim.getSupplierId())
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "供应商不存在：" + claim.getSupplierId()));
		BigDecimal base = supplier.getCooperationScore() == null ? FULL_SCORE : supplier.getCooperationScore();
		BigDecimal updated = base.subtract(delta).max(BigDecimal.ZERO).min(FULL_SCORE);
		supplier.setCooperationScore(updated);
		supplierRepository.save(supplier);

		claim.setScoreDelta(delta);
		claim.setStatus(ST_CONFIRMED);
		returnClaimRepository.save(claim);
		return toVO(claim);
	}

	@Override
	public ReturnClaimVO getByNo(String returnNo) {
		TReturnClaim claim = returnClaimRepository.findByReturnNo(returnNo)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "退供单不存在：" + returnNo));
		return toVO(claim);
	}

	@Override
	public PageResult<ReturnClaimVO> list(Byte status, Long supplierId, int page, int size) {
		PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.max(size, 1),
				Sort.by(Sort.Direction.DESC, "createTime"));
		Page<TReturnClaim> data;
		if (supplierId != null) {
			data = returnClaimRepository.findBySupplierId(supplierId, pageRequest);
		}
		else if (status != null) {
			data = returnClaimRepository.findByStatus(status, pageRequest);
		}
		else {
			data = returnClaimRepository.findAll(pageRequest);
		}
		Page<ReturnClaimVO> mapped = data.map(this::toVO);
		return PageResult.of(mapped.getContent(), mapped.getTotalElements(), mapped.getNumber() + 1, mapped.getSize());
	}

	private String nextNo() {
		return "RC" + LocalDate.now().format(NO_FMT)
				+ String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
	}

	private ReturnClaimVO toVO(TReturnClaim entity) {
		ReturnClaimVO vo = new ReturnClaimVO();
		vo.setId(entity.getId());
		vo.setReturnNo(entity.getReturnNo());
		vo.setSupplierId(entity.getSupplierId());
		vo.setReceiptId(entity.getReceiptId());
		vo.setPoId(entity.getPoId());
		vo.setBatchId(entity.getBatchId());
		vo.setSkuId(entity.getSkuId());
		vo.setReturnQty(entity.getReturnQty());
		vo.setDeductionAmount(entity.getDeductionAmount());
		vo.setClaimAmount(entity.getClaimAmount());
		vo.setTotalAmount(entity.getTotalAmount());
		vo.setIssueType(entity.getIssueType());
		vo.setReason(entity.getReason());
		vo.setStatus(entity.getStatus());
		vo.setScoreDelta(entity.getScoreDelta());
		vo.setCreateTime(entity.getCreateTime());
		return vo;
	}

}