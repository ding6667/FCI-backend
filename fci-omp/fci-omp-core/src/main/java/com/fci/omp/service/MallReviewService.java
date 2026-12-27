package com.fci.omp.service;

import com.fci.art.api.RemoteArtService;
import com.fci.art.api.SkuDetailVO;
import com.fci.common.api.ApiResult;
import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.omp.dto.mall.MallDtos.MyReviewVO;
import com.fci.omp.dto.mall.MallDtos.ReviewCreateCmd;
import com.fci.omp.entity.Review;
import com.fci.omp.repository.ReviewRepository;
import com.fci.oms.api.RemoteOrderService;
import com.fci.store.api.dto.StoreMallBrief;
import com.fci.store.api.service.RemoteStoreService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 顾客端「我的评价」（O8 列表 / O9 提交）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MallReviewService {

	private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

	private final ReviewRepository reviewRepository;

	private final RemoteArtService remoteArtService;

	private final RemoteStoreService remoteStoreService;

	private final RemoteOrderService remoteOrderService;

	public PageResult<MyReviewVO> list(long memberId, int current, int size) {
		int cur = Math.max(1, current);
		int sz = Math.min(Math.max(1, size), 50);
		PageRequest pageable = PageRequest.of(cur - 1, sz, Sort.by(Sort.Direction.DESC, "id"));
		Specification<Review> spec = (root, query, cb) -> cb.and(cb.equal(root.get("memberId"), memberId),
				cb.equal(root.get("isDeleted"), 0));
		Page<Review> page = reviewRepository.findAll(spec, pageable);
		List<MyReviewVO> records = page.getContent().stream().map(this::toVO).toList();
		return PageResult.of(records, page.getTotalElements(), cur, sz);
	}

	@Transactional(rollbackFor = Exception.class)
	public Long create(long memberId, ReviewCreateCmd cmd) {
		if (cmd == null || !StringUtils.hasText(cmd.getOrderNo()) || cmd.getSkuId() == null) {
			throw new BizException(ErrorCode.COMMON_400, "缺少订单号或商品");
		}
		Map<String, Object> order;
		try {
			ApiResult<Map<String, Object>> result = remoteOrderService.orderByNo(cmd.getOrderNo().trim());
			order = result == null || !ApiResult.SUCCESS_CODE.equals(result.getCode()) ? null : result.getData();
		}
		catch (RuntimeException e) {
			log.warn("查询订单失败 orderNo={}", cmd.getOrderNo(), e);
			order = null;
		}
		if (order == null) {
			throw new BizException(ErrorCode.COMMON_404, "订单不存在");
		}
		Long orderMemberId = asLong(order.get("memberId"));
		if (orderMemberId == null || orderMemberId != memberId) {
			throw new BizException(ErrorCode.COMMON_404, "订单不存在");
		}
		Integer status = order.get("status") == null ? null : ((Number) order.get("status")).intValue();
		if (status == null || status != 6) {
			throw new BizException(ErrorCode.COMMON_400, "仅已完成订单可评价");
		}
		Long orderId = asLong(order.get("orderId"));
		validateScore(cmd.getScoreQuality(), "品质评分需在 1–5 之间");
		validateScore(cmd.getScoreDelivery(), "配送评分需在 1–5 之间");
		validateScore(cmd.getScoreService(), "服务评分需在 1–5 之间");
		String content = cmd.getContent() == null ? null : cmd.getContent().trim();
		if (content != null && content.length() > 500) {
			throw new BizException(ErrorCode.COMMON_400, "评价内容不能超过 500 字");
		}
		String issueType = StringUtils.hasText(cmd.getIssueType()) ? cmd.getIssueType().trim().toUpperCase() : "NONE";
		if (!List.of("NONE", "BAD_FRUIT", "SHORT_WEIGHT", "DAMAGE").contains(issueType)) {
			throw new BizException(ErrorCode.COMMON_400, "问题类型不合法");
		}
		if (orderId != null && reviewRepository.existsByMemberIdAndOrderIdAndSkuId(memberId, orderId, cmd.getSkuId())) {
			throw new BizException(ErrorCode.COMMON_400, "该商品已评价");
		}
		Review entity = new Review();
		entity.setOrderId(orderId);
		entity.setOrderItemId(cmd.getOrderItemId());
		entity.setMemberId(memberId);
		entity.setSkuId(cmd.getSkuId());
		entity.setStoreId(cmd.getStoreId());
		entity.setScoreQuality(cmd.getScoreQuality());
		entity.setScoreDelivery(cmd.getScoreDelivery());
		entity.setScoreService(cmd.getScoreService());
		entity.setContent(content);
		entity.setIssueType(issueType);
		entity.setVisibleFlag(1);
		reviewRepository.save(entity);
		return entity.getId();
	}

	private MyReviewVO toVO(Review r) {
		MyReviewVO vo = new MyReviewVO();
		vo.setId(r.getId());
		vo.setSkuId(r.getSkuId());
		vo.setSkuName(skuName(r.getSkuId()));
		vo.setIconKey(MallCatalogService.deriveIconKey(vo.getSkuName()));
		vo.setStoreName(storeName(r.getStoreId()));
		vo.setScoreQuality(r.getScoreQuality());
		vo.setScoreDelivery(r.getScoreDelivery());
		vo.setScoreService(r.getScoreService());
		vo.setContent(r.getContent());
		vo.setIssueType(r.getIssueType());
		vo.setIssueTypeText(issueTypeText(r.getIssueType()));
		vo.setReplyContent(r.getReplyContent());
		vo.setCreateTimeText(timeText(r.getCreateTime()));
		return vo;
	}

	private static void validateScore(Integer score, String message) {
		if (score == null || score < 1 || score > 5) {
			throw new BizException(ErrorCode.COMMON_400, message);
		}
	}

	private String skuName(Long skuId) {
		if (skuId == null) {
			return "商品";
		}
		try {
			ApiResult<SkuDetailVO> result = remoteArtService.getSkuDetail(skuId);
			if (result != null && ApiResult.SUCCESS_CODE.equals(result.getCode()) && result.getData() != null
					&& result.getData().getProductName() != null) {
				return result.getData().getProductName();
			}
		}
		catch (RuntimeException e) {
			log.debug("查询商品名称失败 skuId={}", skuId);
		}
		return "商品";
	}

	private String storeName(Long storeId) {
		if (storeId == null) {
			return "门店";
		}
		try {
			ApiResult<StoreMallBrief> result = remoteStoreService.mallBrief(storeId);
			if (result != null && ApiResult.SUCCESS_CODE.equals(result.getCode()) && result.getData() != null
					&& result.getData().storeName() != null) {
				return result.getData().storeName();
			}
		}
		catch (RuntimeException e) {
			log.debug("查询门店名称失败 storeId={}", storeId);
		}
		return "门店" + storeId;
	}

	private static String issueTypeText(String issueType) {
		if (issueType == null) {
			return null;
		}
		return switch (issueType) {
			case "BAD_FRUIT" -> "坏果";
			case "SHORT_WEIGHT" -> "缺重";
			case "DAMAGE" -> "破损";
			default -> null;
		};
	}

	private static String timeText(LocalDateTime time) {
		if (time == null) {
			return "";
		}
		LocalDate today = LocalDate.now();
		String hm = time.format(HM);
		if (time.toLocalDate().equals(today)) {
			return "今天 " + hm;
		}
		if (time.toLocalDate().equals(today.minusDays(1))) {
			return "昨天 " + hm;
		}
		if (time.getYear() == today.getYear()) {
			return String.format("%02d-%02d %s", time.getMonthValue(), time.getDayOfMonth(), hm);
		}
		return String.format("%04d-%02d-%02d %s", time.getYear(), time.getMonthValue(), time.getDayOfMonth(), hm);
	}

	private static Long asLong(Object value) {
		if (value == null) {
			return null;
		}
		if (value instanceof Number n) {
			return n.longValue();
		}
		try {
			return Long.valueOf(String.valueOf(value));
		}
		catch (NumberFormatException e) {
			return null;
		}
	}
}