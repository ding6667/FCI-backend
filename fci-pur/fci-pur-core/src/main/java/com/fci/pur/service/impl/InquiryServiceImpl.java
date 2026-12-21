package com.fci.pur.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.pur.dto.cmd.InquiryCreateCmd;
import com.fci.pur.dto.cmd.InquiryQuoteCmd;
import com.fci.pur.dto.vo.InquiryQuoteVO;
import com.fci.pur.dto.vo.InquiryVO;
import com.fci.pur.entity.TInquiry;
import com.fci.pur.entity.TInquiryQuote;
import com.fci.pur.repository.InquiryQuoteRepository;
import com.fci.pur.repository.InquiryRepository;
import com.fci.pur.repository.SupplierRepository;
import com.fci.pur.service.InquiryService;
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
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 询价比价实现（SCM-002）。
 *
 * <p>
 * 择优算法：对全部报价按价格、账期、时效三因子归一化后加权求和（满分 100）：
 * priceScore = 最低价/本价×100（越便宜越高）；creditScore = 本账期/最高账期×100（账期越长越高）；
 * leadScore = 最短时效/本时效×100（到货越快越高）；综合 = 0.60·价格 + 0.25·账期 + 0.15·时效，
 * 权重可按采购策略调整，取最高分为中标供应商。
 * </p>
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class InquiryServiceImpl implements InquiryService {

	private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

	private static final BigDecimal W_PRICE = new BigDecimal("0.60");

	private static final BigDecimal W_CREDIT = new BigDecimal("0.25");

	private static final BigDecimal W_LEAD = new BigDecimal("0.15");

	private static final BigDecimal HUNDRED = new BigDecimal("100");

	private static final int SCALE_SCORE = 2;

	private final InquiryRepository inquiryRepository;

	private final InquiryQuoteRepository quoteRepository;

	private final SupplierRepository supplierRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public InquiryVO create(InquiryCreateCmd cmd, String idempotencyKey) {
		if (StrUtil.isNotBlank(idempotencyKey)) {
			TInquiry existing = inquiryRepository.findByIdempotencyKey(idempotencyKey).orElse(null);
			if (existing != null) {
				return toVO(existing);
			}
		}
		TInquiry inquiry = new TInquiry();
		inquiry.setInquiryNo(nextNo());
		inquiry.setStoreId(cmd.getStoreId());
		inquiry.setSkuId(cmd.getSkuId());
		inquiry.setPurchaseQty(cmd.getPurchaseQty());
		inquiry.setExpectArriveDate(cmd.getExpectArriveDate());
		inquiry.setStatus((byte) 0);
		inquiry.setRemark(cmd.getRemark());
		inquiry.setIdempotencyKey(idempotencyKey);
		inquiryRepository.save(inquiry);
		return toVO(inquiry);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public InquiryVO addQuote(String inquiryNo, InquiryQuoteCmd cmd, String idempotencyKey) {
		TInquiry inquiry = inquiryRepository.findByInquiryNo(inquiryNo)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "询价单不存在：" + inquiryNo));
		if (inquiry.getStatus() != null && inquiry.getStatus() != 0) {
			throw new BizException(ErrorCode.COMMON_409, "询价单已定标或已取消，不可再报价");
		}
		if (StrUtil.isNotBlank(idempotencyKey) && quoteRepository.findByIdempotencyKey(idempotencyKey).isPresent()) {
			return toVO(inquiry);
		}
		supplierRepository.findById(cmd.getSupplierId())
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "供应商不存在：" + cmd.getSupplierId()));

		TInquiryQuote quote = quoteRepository.findByInquiryIdAndSupplierId(inquiry.getId(), cmd.getSupplierId())
			.orElseGet(TInquiryQuote::new);
		quote.setInquiryId(inquiry.getId());
		quote.setSupplierId(cmd.getSupplierId());
		quote.setUnitPrice(cmd.getUnitPrice());
		quote.setCreditDays(cmd.getCreditDays());
		quote.setLeadTimeDays(cmd.getLeadTimeDays());
		quote.setRemark(cmd.getRemark());
		quote.setSelected((byte) 0);
		quote.setIdempotencyKey(idempotencyKey);
		quoteRepository.save(quote);
		return toVO(inquiry);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public InquiryVO award(String inquiryNo) {
		TInquiry inquiry = inquiryRepository.findByInquiryNo(inquiryNo)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "询价单不存在：" + inquiryNo));
		if (inquiry.getStatus() != null && inquiry.getStatus() != 0) {
			throw new BizException(ErrorCode.COMMON_409, "询价单状态不允许定标：" + inquiry.getStatus());
		}
		List<TInquiryQuote> quotes = quoteRepository.findByInquiryId(inquiry.getId());
		if (quotes.isEmpty()) {
			throw new BizException(ErrorCode.COMMON_400, "尚无供应商报价，无法定标");
		}
		BigDecimal minPrice = quotes.stream()
			.map(TInquiryQuote::getUnitPrice)
			.filter(p -> p != null && p.compareTo(BigDecimal.ZERO) > 0)
			.min(Comparator.naturalOrder())
			.orElse(BigDecimal.ONE);
		int maxCredit = quotes.stream()
			.mapToInt(q -> q.getCreditDays() == null ? 0 : q.getCreditDays())
			.max()
			.orElse(0);
		int minLead = quotes.stream()
			.mapToInt(q -> q.getLeadTimeDays() == null ? 0 : q.getLeadTimeDays())
			.min()
			.orElse(0);

		TInquiryQuote best = null;
		for (TInquiryQuote q : quotes) {
			BigDecimal priceScore = scoreLowerBetter(q.getUnitPrice(), minPrice);
			BigDecimal creditScore = scoreHigherBetter(q.getCreditDays(), maxCredit);
			BigDecimal leadScore = scoreLowerBetter(q.getLeadTimeDays(), BigDecimal.valueOf(minLead));
			BigDecimal weightSum = priceScore.multiply(W_PRICE)
				.add(creditScore.multiply(W_CREDIT))
				.add(leadScore.multiply(W_LEAD))
				.setScale(SCALE_SCORE, RoundingMode.HALF_UP);
			q.setPriceScore(priceScore);
			q.setCreditScore(creditScore);
			q.setLeadScore(leadScore);
			q.setScore(weightSum);
			q.setSelected((byte) 0);
			if (best == null || weightSum.compareTo(best.getScore()) > 0) {
				best = q;
			}
		}
		best.setSelected((byte) 1);
		quoteRepository.saveAll(quotes);

		inquiry.setStatus((byte) 1);
		inquiry.setSelectedSupplierId(best.getSupplierId());
		inquiryRepository.save(inquiry);
		return toVO(inquiry);
	}

	@Override
	public InquiryVO getByNo(String inquiryNo) {
		TInquiry inquiry = inquiryRepository.findByInquiryNo(inquiryNo)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "询价单不存在：" + inquiryNo));
		return toVO(inquiry);
	}

	@Override
	public PageResult<InquiryVO> list(Byte status, int page, int size) {
		PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.max(size, 1),
				Sort.by(Sort.Direction.DESC, "createTime"));
		Page<TInquiry> data = status == null ? inquiryRepository.findAll(pageRequest)
				: inquiryRepository.findByStatus(status, pageRequest);
		Page<InquiryVO> mapped = data.map(this::toVO);
		return PageResult.of(mapped.getContent(), mapped.getTotalElements(), mapped.getNumber() + 1, mapped.getSize());
	}

	private BigDecimal scoreLowerBetter(Number actual, BigDecimal best) {
		if (actual == null || best == null || best.compareTo(BigDecimal.ZERO) <= 0) {
			return HUNDRED.setScale(SCALE_SCORE, RoundingMode.HALF_UP);
		}
		BigDecimal value = new BigDecimal(actual.toString());
		if (value.compareTo(BigDecimal.ZERO) <= 0) {
			return BigDecimal.ZERO.setScale(SCALE_SCORE, RoundingMode.HALF_UP);
		}
		return best.divide(value, 4, RoundingMode.HALF_UP).multiply(HUNDRED).setScale(SCALE_SCORE, RoundingMode.HALF_UP);
	}

	private BigDecimal scoreHigherBetter(Integer actual, int best) {
		if (best <= 0) {
			return HUNDRED.setScale(SCALE_SCORE, RoundingMode.HALF_UP);
		}
		int value = actual == null ? 0 : actual;
		return new BigDecimal(value).divide(new BigDecimal(best), 4, RoundingMode.HALF_UP)
			.multiply(HUNDRED)
			.setScale(SCALE_SCORE, RoundingMode.HALF_UP);
	}

	private String nextNo() {
		return "INQ" + LocalDate.now().format(NO_FMT)
				+ String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
	}

	private InquiryVO toVO(TInquiry inquiry) {
		InquiryVO vo = new InquiryVO();
		vo.setId(inquiry.getId());
		vo.setInquiryNo(inquiry.getInquiryNo());
		vo.setStoreId(inquiry.getStoreId());
		vo.setSkuId(inquiry.getSkuId());
		vo.setPurchaseQty(inquiry.getPurchaseQty());
		vo.setExpectArriveDate(inquiry.getExpectArriveDate());
		vo.setStatus(inquiry.getStatus());
		vo.setSelectedSupplierId(inquiry.getSelectedSupplierId());
		vo.setRemark(inquiry.getRemark());
		vo.setCreateTime(inquiry.getCreateTime());
		vo.setQuotes(quoteRepository.findByInquiryId(inquiry.getId())
			.stream()
			.sorted(Comparator.comparing((TInquiryQuote q) -> q.getScore() == null ? BigDecimal.valueOf(-1) : q.getScore())
				.reversed())
			.map(this::toQuoteVO)
			.toList());
		return vo;
	}

	private InquiryQuoteVO toQuoteVO(TInquiryQuote quote) {
		InquiryQuoteVO vo = new InquiryQuoteVO();
		vo.setId(quote.getId());
		vo.setInquiryId(quote.getInquiryId());
		vo.setSupplierId(quote.getSupplierId());
		vo.setUnitPrice(quote.getUnitPrice());
		vo.setCreditDays(quote.getCreditDays());
		vo.setLeadTimeDays(quote.getLeadTimeDays());
		vo.setPriceScore(quote.getPriceScore());
		vo.setCreditScore(quote.getCreditScore());
		vo.setLeadScore(quote.getLeadScore());
		vo.setScore(quote.getScore());
		vo.setSelected(quote.getSelected());
		vo.setRemark(quote.getRemark());
		return vo;
	}

}