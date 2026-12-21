package com.fci.pur.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.pur.constant.PurConstants;
import com.fci.pur.dto.cmd.SupplierPaymentCmd;
import com.fci.pur.dto.cmd.SupplierStatementGenerateCmd;
import com.fci.pur.dto.vo.SupplierPaymentVO;
import com.fci.pur.dto.vo.SupplierStatementVO;
import com.fci.pur.entity.TGoodsReceipt;
import com.fci.pur.entity.TReturnClaim;
import com.fci.pur.entity.TSupplier;
import com.fci.pur.entity.TSupplierPayment;
import com.fci.pur.entity.TSupplierStatement;
import com.fci.pur.repository.GoodsReceiptRepository;
import com.fci.pur.repository.ReturnClaimRepository;
import com.fci.pur.repository.SupplierPaymentRepository;
import com.fci.pur.repository.SupplierRepository;
import com.fci.pur.repository.SupplierStatementRepository;
import com.fci.pur.service.SupplierStatementService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 供应商对账实现（SCM-008）。
 *
 * <p>
 * 应付口径：应付 = 期间实收（验收合格金额汇总，状态∈{合格入库,部分拒收}）− 期间已确认退供索赔合计；
 * 到期日 = 期间止 + 供应商账期天数；付款累计回写已付与结清状态。同供应商同周期重复生成幂等返回首次结果。
 * </p>
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class SupplierStatementServiceImpl implements SupplierStatementService {

	private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

	private static final byte ST_UNPAID = 0;

	private static final byte ST_PARTIAL = 1;

	private static final byte ST_SETTLED = 2;

	private static final byte PAY_SUCCESS = 1;

	private static final byte CLAIM_CONFIRMED = 1;

	private final SupplierStatementRepository statementRepository;

	private final SupplierPaymentRepository paymentRepository;

	private final GoodsReceiptRepository goodsReceiptRepository;

	private final ReturnClaimRepository returnClaimRepository;

	private final SupplierRepository supplierRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public SupplierStatementVO generate(SupplierStatementGenerateCmd cmd, String idempotencyKey) {
		if (cmd.getPeriodStart().isAfter(cmd.getPeriodEnd())) {
			throw new BizException(ErrorCode.COMMON_400, "对账期间起不能晚于期间止");
		}
		TSupplierStatement existing = statementRepository
			.findBySupplierIdAndPeriodStartAndPeriodEnd(cmd.getSupplierId(), cmd.getPeriodStart(), cmd.getPeriodEnd())
			.orElse(null);
		if (existing != null) {
			return toVO(existing);
		}
		TSupplier supplier = supplierRepository.findById(cmd.getSupplierId())
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "供应商不存在：" + cmd.getSupplierId()));

		LocalDateTime start = cmd.getPeriodStart().atStartOfDay();
		LocalDateTime end = cmd.getPeriodEnd().atTime(LocalTime.MAX);

		BigDecimal receiptAmount = goodsReceiptRepository
			.findBySupplierIdAndArriveTimeBetween(cmd.getSupplierId(), start, end)
			.stream()
			.filter(r -> r.getStatus() != null
					&& (r.getStatus() == PurConstants.RECEIPT_PASSED
							|| r.getStatus() == PurConstants.RECEIPT_PARTIAL_REJECTED))
			.map(TGoodsReceipt::getTotalAmount)
			.filter(a -> a != null)
			.reduce(BigDecimal.ZERO, BigDecimal::add)
			.setScale(2, RoundingMode.HALF_UP);
		BigDecimal claimAmount = returnClaimRepository
			.findBySupplierIdAndStatusAndCreateTimeBetween(cmd.getSupplierId(), CLAIM_CONFIRMED, start, end)
			.stream()
			.map(TReturnClaim::getTotalAmount)
			.filter(a -> a != null)
			.reduce(BigDecimal.ZERO, BigDecimal::add)
			.setScale(2, RoundingMode.HALF_UP);
		BigDecimal payable = receiptAmount.subtract(claimAmount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

		Integer creditDays = supplier.getCreditDays();
		TSupplierStatement statement = new TSupplierStatement();
		statement.setStatementNo(nextNo());
		statement.setSupplierId(cmd.getSupplierId());
		statement.setPeriodStart(cmd.getPeriodStart());
		statement.setPeriodEnd(cmd.getPeriodEnd());
		statement.setReceiptAmount(receiptAmount);
		statement.setClaimAmount(claimAmount);
		statement.setPayableAmount(payable);
		statement.setPaidAmount(BigDecimal.ZERO);
		statement.setCreditDays(creditDays);
		statement.setDueDate(creditDays == null ? cmd.getPeriodEnd() : cmd.getPeriodEnd().plusDays(creditDays));
		statement.setStatus(ST_UNPAID);
		statement.setIdempotencyKey(idempotencyKey);
		statementRepository.save(statement);
		return toVO(statement);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public SupplierStatementVO pay(String statementNo, SupplierPaymentCmd cmd, String idempotencyKey) {
		TSupplierStatement statement = statementRepository.findByStatementNo(statementNo)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "对账单不存在：" + statementNo));
		if (StrUtil.isNotBlank(idempotencyKey) && paymentRepository.findByIdempotencyKey(idempotencyKey).isPresent()) {
			return toVO(statement);
		}
		if (statement.getStatus() != null && statement.getStatus() == ST_SETTLED) {
			throw new BizException(ErrorCode.COMMON_409, "对账单已结清，无需再付款");
		}
		BigDecimal outstanding = statement.getPayableAmount().subtract(statement.getPaidAmount());
		if (cmd.getAmount().compareTo(outstanding) > 0) {
			throw new BizException(ErrorCode.COMMON_400, "付款金额超过应付余额：" + outstanding);
		}

		TSupplierPayment payment = new TSupplierPayment();
		payment.setPaymentNo(nextPaymentNo());
		payment.setStatementId(statement.getId());
		payment.setSupplierId(statement.getSupplierId());
		payment.setAmount(cmd.getAmount());
		payment.setPayDate(cmd.getPayDate());
		payment.setPayMethod(cmd.getPayMethod());
		payment.setStatus(PAY_SUCCESS);
		payment.setIdempotencyKey(idempotencyKey);
		paymentRepository.save(payment);

		BigDecimal paid = statement.getPaidAmount().add(cmd.getAmount()).setScale(2, RoundingMode.HALF_UP);
		statement.setPaidAmount(paid);
		statement.setStatus(paid.compareTo(statement.getPayableAmount()) >= 0 ? ST_SETTLED : ST_PARTIAL);
		statementRepository.save(statement);
		return toVO(statement);
	}

	@Override
	public SupplierStatementVO getByNo(String statementNo) {
		TSupplierStatement statement = statementRepository.findByStatementNo(statementNo)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "对账单不存在：" + statementNo));
		return toVO(statement);
	}

	@Override
	public PageResult<SupplierStatementVO> list(Long supplierId, Byte status, int page, int size) {
		PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.max(size, 1),
				Sort.by(Sort.Direction.DESC, "createTime"));
		Page<TSupplierStatement> data;
		if (supplierId != null) {
			data = statementRepository.findBySupplierId(supplierId, pageRequest);
		}
		else if (status != null) {
			data = statementRepository.findByStatus(status, pageRequest);
		}
		else {
			data = statementRepository.findAll(pageRequest);
		}
		Page<SupplierStatementVO> mapped = data.map(this::toVO);
		return PageResult.of(mapped.getContent(), mapped.getTotalElements(), mapped.getNumber() + 1, mapped.getSize());
	}

	private String nextNo() {
		return "SS" + LocalDate.now().format(NO_FMT)
				+ String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
	}

	private String nextPaymentNo() {
		return "SP" + LocalDate.now().format(NO_FMT)
				+ String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
	}

	private SupplierStatementVO toVO(TSupplierStatement statement) {
		SupplierStatementVO vo = new SupplierStatementVO();
		vo.setId(statement.getId());
		vo.setStatementNo(statement.getStatementNo());
		vo.setSupplierId(statement.getSupplierId());
		vo.setPeriodStart(statement.getPeriodStart());
		vo.setPeriodEnd(statement.getPeriodEnd());
		vo.setReceiptAmount(statement.getReceiptAmount());
		vo.setClaimAmount(statement.getClaimAmount());
		vo.setPayableAmount(statement.getPayableAmount());
		vo.setPaidAmount(statement.getPaidAmount());
		vo.setCreditDays(statement.getCreditDays());
		vo.setDueDate(statement.getDueDate());
		vo.setStatus(statement.getStatus());
		vo.setCreateTime(statement.getCreateTime());
		vo.setPayments(paymentRepository.findByStatementId(statement.getId()).stream().map(this::toPaymentVO).toList());
		return vo;
	}

	private SupplierPaymentVO toPaymentVO(TSupplierPayment payment) {
		SupplierPaymentVO vo = new SupplierPaymentVO();
		vo.setId(payment.getId());
		vo.setPaymentNo(payment.getPaymentNo());
		vo.setStatementId(payment.getStatementId());
		vo.setSupplierId(payment.getSupplierId());
		vo.setAmount(payment.getAmount());
		vo.setPayDate(payment.getPayDate());
		vo.setPayMethod(payment.getPayMethod());
		vo.setStatus(payment.getStatus());
		vo.setCreateTime(payment.getCreateTime());
		return vo;
	}

}