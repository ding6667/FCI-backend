package com.fci.crm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.crm.constant.CrmConstants;
import com.fci.crm.constant.CrmErrors;
import com.fci.crm.dto.BehaviorDtos.BehaviorConsentCmd;
import com.fci.crm.dto.BehaviorDtos.BehaviorConsentVO;
import com.fci.crm.dto.BehaviorDtos.BehaviorDatasetQuery;
import com.fci.crm.dto.BehaviorDtos.BehaviorDatasetRow;
import com.fci.crm.dto.BehaviorDtos.BehaviorDatasetVO;
import com.fci.crm.dto.BehaviorDtos.BehaviorEventQuery;
import com.fci.crm.dto.BehaviorDtos.BehaviorEventReportCmd;
import com.fci.crm.dto.BehaviorDtos.BehaviorEventVO;
import com.fci.crm.dto.MarketingDtos.TagRefreshCmd;
import com.fci.crm.entity.BehaviorConsent;
import com.fci.crm.entity.BehaviorEvent;
import com.fci.crm.mapper.BehaviorConsentMapper;
import com.fci.crm.mapper.BehaviorEventMapper;
import com.fci.crm.service.BehaviorEventService;
import com.fci.crm.service.MarketingService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 用户行为采集实现。
 *
 * <p>BEHAV-002：入库统一事件类型/会员/SKU/门店/渠道标准编码；BEHAV-003：采集成功后尽力触发营销域
 * RFM 标签刷新；BEHAV-005：授权留痕、撤回即匿名化历史事件、供数字段只暴露标准化编码。</p>
 */
@Service
@RequiredArgsConstructor
public class BehaviorEventServiceImpl implements BehaviorEventService {

	/** 分页/导出上限，避免一次性承载过大。 */
	private static final long PAGE_SIZE_MAX = 200L;

	private static final int EXPORT_LIMIT_DEFAULT = 5000;

	private static final int EXPORT_LIMIT_MAX = 20000;

	private final BehaviorEventMapper behaviorEventMapper;

	private final BehaviorConsentMapper behaviorConsentMapper;

	private final MarketingService marketingService;

	@Override
	public BehaviorEventVO report(BehaviorEventReportCmd cmd) {
		BehaviorEvent existing = findByIdempotentKey(cmd.getIdempotentKey());
		if (existing != null) {
			return toVO(existing);
		}
		String eventType = normalizeEventType(cmd.getEventType());
		boolean anonymize = Integer.valueOf(1).equals(cmd.getAnonymized())
				|| Objects.equals(cmd.getConsentStatus(), CrmConstants.CONSENT_WITHDRAWN);

		BehaviorEvent event = new BehaviorEvent();
		event.setEventType(eventType);
		event.setSkuId(cmd.getSkuId());
		event.setSkuCode(resolveCode(cmd.getSkuCode(), cmd.getSkuId(), "SKU"));
		event.setStoreId(cmd.getStoreId());
		event.setStoreCode(resolveCode(cmd.getStoreCode(), cmd.getStoreId(), "STORE"));
		event.setChannel(cmd.getChannel());
		event.setChannelCode(normalizeChannelCode(cmd.getChannelCode(), cmd.getChannel()));
		event.setAmount(cmd.getAmount());
		event.setOccurTime(cmd.getOccurTime() == null ? LocalDateTime.now() : cmd.getOccurTime());
		event.setConsentStatus(cmd.getConsentStatus() == null ? CrmConstants.CONSENT_GRANTED : cmd.getConsentStatus());
		event.setIdempotentKey(cmd.getIdempotentKey());
		if (anonymize) {
			event.setAnonymized(1);
			event.setMemberId(null);
			event.setMemberCode(anonymizedMemberCode(cmd.getMemberId()));
			event.setRawPayload(null);
			event.setConsentStatus(CrmConstants.CONSENT_WITHDRAWN);
		}
		else {
			event.setAnonymized(0);
			event.setMemberId(cmd.getMemberId());
			event.setMemberCode(resolveCode(cmd.getMemberCode(), cmd.getMemberId(), "M"));
			event.setRawPayload(cmd.getRawPayload());
		}
		try {
			behaviorEventMapper.insert(event);
		}
		catch (DuplicateKeyException ex) {
			BehaviorEvent duplicated = findByIdempotentKey(cmd.getIdempotentKey());
			if (duplicated != null) {
				return toVO(duplicated);
			}
			throw new BizException(CrmErrors.BEHAV_004, "幂等键冲突");
		}
		triggerTagRefresh(event);
		return toVO(event);
	}

	@Override
	public PageResult<BehaviorEventVO> pageEvents(BehaviorEventQuery query) {
		long current = Math.max(query.getCurrent(), 1);
		long size = Math.min(Math.max(query.getSize(), 1), PAGE_SIZE_MAX);
		Page<BehaviorEvent> page = behaviorEventMapper.selectPage(new Page<>(current, size),
				eventWrapper(query.getEventType(), query.getMemberId(), query.getStartTime(), query.getEndTime(),
						query.getChannelCode())
					.select(BehaviorEvent::getId, BehaviorEvent::getEventType, BehaviorEvent::getMemberId,
							BehaviorEvent::getMemberCode, BehaviorEvent::getSkuId, BehaviorEvent::getSkuCode,
							BehaviorEvent::getStoreId, BehaviorEvent::getStoreCode, BehaviorEvent::getChannel,
							BehaviorEvent::getChannelCode, BehaviorEvent::getAmount, BehaviorEvent::getOccurTime,
							BehaviorEvent::getConsentStatus, BehaviorEvent::getAnonymized, BehaviorEvent::getCreateTime)
					.orderByDesc(BehaviorEvent::getOccurTime)
					.orderByDesc(BehaviorEvent::getId));
		return PageResult.of(page.getRecords().stream().map(this::toVO).toList(),
				page.getTotal(), page.getCurrent(), page.getSize());
	}

	@Override
	public BehaviorDatasetVO dataset(BehaviorDatasetQuery query) {
		BehaviorDatasetVO result = new BehaviorDatasetVO();
		Long total = behaviorEventMapper.selectCount(eventWrapper(query.getEventType(), query.getMemberId(),
				query.getStartTime(), query.getEndTime(), query.getChannelCode()));
		result.setTotal(total == null ? 0L : total);

		LambdaQueryWrapper<BehaviorEvent> wrapper = eventWrapper(query.getEventType(), query.getMemberId(),
				query.getStartTime(), query.getEndTime(), query.getChannelCode())
			.select(BehaviorEvent::getId, BehaviorEvent::getEventType, BehaviorEvent::getMemberCode,
					BehaviorEvent::getSkuCode, BehaviorEvent::getStoreCode, BehaviorEvent::getChannelCode,
					BehaviorEvent::getAmount, BehaviorEvent::getOccurTime, BehaviorEvent::getConsentStatus,
					BehaviorEvent::getAnonymized)
			.orderByDesc(BehaviorEvent::getOccurTime)
			.orderByDesc(BehaviorEvent::getId);

		List<BehaviorEvent> rows;
		if (query.isExport()) {
			int limit = query.getLimit() == null ? EXPORT_LIMIT_DEFAULT
					: Math.min(Math.max(query.getLimit(), 1), EXPORT_LIMIT_MAX);
			rows = behaviorEventMapper.selectList(wrapper.last("LIMIT " + limit));
			result.setTruncated(result.getTotal() > rows.size());
		}
		else {
			long current = Math.max(query.getCurrent(), 1);
			long size = Math.min(Math.max(query.getSize(), 1), PAGE_SIZE_MAX);
			Page<BehaviorEvent> page = behaviorEventMapper.selectPage(new Page<>(current, size), wrapper);
			rows = page.getRecords();
		}
		result.setRows(rows.stream().map(this::toDatasetRow).toList());
		return result;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public BehaviorConsentVO applyConsent(BehaviorConsentCmd cmd) {
		Integer status = cmd.getConsentStatus();
		if (!Objects.equals(status, CrmConstants.CONSENT_GRANTED)
				&& !Objects.equals(status, CrmConstants.CONSENT_WITHDRAWN)) {
			throw new BizException(CrmErrors.BEHAV_005, CrmErrors.BEHAV_CONSENT_INVALID);
		}
		if (StringUtils.hasText(cmd.getIdempotentKey())) {
			BehaviorConsent duplicated = behaviorConsentMapper.selectOne(Wrappers.<BehaviorConsent>lambdaQuery()
				.eq(BehaviorConsent::getIdempotentKey, cmd.getIdempotentKey())
				.last("LIMIT 1"));
			if (duplicated != null) {
				return toVO(duplicated, 0);
			}
		}
		BehaviorConsent consent = new BehaviorConsent();
		consent.setMemberId(cmd.getMemberId());
		consent.setMemberCode("M" + cmd.getMemberId());
		consent.setConsentStatus(status);
		consent.setPurpose(cmd.getPurpose());
		consent.setSource(cmd.getSource());
		consent.setRemark(cmd.getRemark());
		consent.setIdempotentKey(StringUtils.hasText(cmd.getIdempotentKey()) ? cmd.getIdempotentKey() : null);
		behaviorConsentMapper.insert(consent);

		int anonymizedCount = 0;
		if (Objects.equals(status, CrmConstants.CONSENT_WITHDRAWN)) {
			anonymizedCount = behaviorEventMapper.update(null, Wrappers.<BehaviorEvent>lambdaUpdate()
				.eq(BehaviorEvent::getMemberId, cmd.getMemberId())
				.eq(BehaviorEvent::getAnonymized, 0)
				.set(BehaviorEvent::getAnonymized, 1)
				.set(BehaviorEvent::getMemberId, null)
				.set(BehaviorEvent::getMemberCode, anonymizedMemberCode(cmd.getMemberId()))
				.set(BehaviorEvent::getRawPayload, null));
		}
		return toVO(consent, anonymizedCount);
	}

	private LambdaQueryWrapper<BehaviorEvent> eventWrapper(String eventType, Long memberId, LocalDateTime startTime,
			LocalDateTime endTime, String channelCode) {
		return Wrappers.<BehaviorEvent>lambdaQuery()
			.eq(StringUtils.hasText(eventType), BehaviorEvent::getEventType,
					eventType == null ? null : normalizeEventTypeQuietly(eventType))
			.eq(memberId != null, BehaviorEvent::getMemberId, memberId)
			.ge(startTime != null, BehaviorEvent::getOccurTime, startTime)
			.le(endTime != null, BehaviorEvent::getOccurTime, endTime)
			.eq(StringUtils.hasText(channelCode), BehaviorEvent::getChannelCode,
					channelCode == null ? null : channelCode.trim().toUpperCase());
	}

	private BehaviorEvent findByIdempotentKey(String idempotentKey) {
		if (!StringUtils.hasText(idempotentKey)) {
			return null;
		}
		return behaviorEventMapper.selectOne(Wrappers.<BehaviorEvent>lambdaQuery()
			.eq(BehaviorEvent::getIdempotentKey, idempotentKey)
			.last("LIMIT 1"));
	}

	/**
	 * 标准化事件类型：接受标准码或中文别名，其它视为非法（BEHAV-001）。
	 */
	private String normalizeEventType(String raw) {
		String normalized = normalizeEventTypeQuietly(raw);
		if (normalized == null) {
			throw new BizException(CrmErrors.BEHAV_001, CrmErrors.BEHAV_EVENT_TYPE_INVALID);
		}
		return normalized;
	}

	private String normalizeEventTypeQuietly(String raw) {
		if (!StringUtils.hasText(raw)) {
			return null;
		}
		String trimmed = raw.trim();
		switch (trimmed) {
			case "下单":
				return CrmConstants.BEHAV_EVENT_ORDER;
			case "支付":
				return CrmConstants.BEHAV_EVENT_PAY;
			case "自提":
				return CrmConstants.BEHAV_EVENT_PICKUP;
			case "评价":
				return CrmConstants.BEHAV_EVENT_REVIEW;
			case "退货":
				return CrmConstants.BEHAV_EVENT_REFUND;
			default:
				break;
		}
		String upper = trimmed.toUpperCase();
		if (CrmConstants.BEHAV_EVENT_ORDER.equals(upper) || CrmConstants.BEHAV_EVENT_PAY.equals(upper)
				|| CrmConstants.BEHAV_EVENT_PICKUP.equals(upper) || CrmConstants.BEHAV_EVENT_REVIEW.equals(upper)
				|| CrmConstants.BEHAV_EVENT_REFUND.equals(upper)) {
			return upper;
		}
		return null;
	}

	/**
	 * 标准化渠道编码：优先取显式 channelCode，否则由原始渠道归一化，兜底 UNKNOWN。
	 */
	private String normalizeChannelCode(String channelCode, String channel) {
		if (StringUtils.hasText(channelCode)) {
			return channelCode.trim().toUpperCase();
		}
		if (StringUtils.hasText(channel)) {
			String value = channel.trim();
			if (value.contains("小程序") || value.equalsIgnoreCase("MP")) {
				return "MP";
			}
			if (value.contains("门店") || value.equalsIgnoreCase("STORE")) {
				return "STORE";
			}
			if (value.equalsIgnoreCase("POS")) {
				return "POS";
			}
			if (value.contains("平台") || value.equalsIgnoreCase("PLATFORM")) {
				return "PLATFORM";
			}
		}
		return "UNKNOWN";
	}

	private String resolveCode(String provided, Long id, String prefix) {
		if (StringUtils.hasText(provided)) {
			return provided.trim();
		}
		return id == null ? null : prefix + id;
	}

	private String anonymizedMemberCode(Long memberId) {
		if (memberId == null) {
			return "ANON";
		}
		return "ANON_" + Integer.toHexString(Objects.hash("fci-behavior", memberId)).toUpperCase();
	}

	/**
	 * BEHAV-003：复用营销域标签能力，采集成功后尽力刷新该会员 RFM 标签；失败不影响采集主流程。
	 */
	private void triggerTagRefresh(BehaviorEvent event) {
		if (event.getMemberId() == null
				|| !Objects.equals(event.getConsentStatus(), CrmConstants.CONSENT_GRANTED)) {
			return;
		}
		try {
			TagRefreshCmd refresh = new TagRefreshCmd();
			refresh.setMemberId(event.getMemberId());
			marketingService.refreshTags(refresh);
		}
		catch (RuntimeException ignored) {
			// 标签刷新为尽力而为，不阻断行为采集
		}
	}

	private BehaviorEventVO toVO(BehaviorEvent event) {
		BehaviorEventVO vo = new BehaviorEventVO();
		vo.setId(event.getId());
		vo.setEventType(event.getEventType());
		vo.setMemberId(event.getMemberId());
		vo.setMemberCode(event.getMemberCode());
		vo.setSkuId(event.getSkuId());
		vo.setSkuCode(event.getSkuCode());
		vo.setStoreId(event.getStoreId());
		vo.setStoreCode(event.getStoreCode());
		vo.setChannel(event.getChannel());
		vo.setChannelCode(event.getChannelCode());
		vo.setAmount(event.getAmount());
		vo.setOccurTime(event.getOccurTime());
		vo.setConsentStatus(event.getConsentStatus());
		vo.setAnonymized(event.getAnonymized());
		vo.setCreateTime(event.getCreateTime());
		return vo;
	}

	private BehaviorDatasetRow toDatasetRow(BehaviorEvent event) {
		BehaviorDatasetRow row = new BehaviorDatasetRow();
		row.setEventId(event.getId());
		row.setEventType(event.getEventType());
		row.setMemberCode(event.getMemberCode());
		row.setSkuCode(event.getSkuCode());
		row.setStoreCode(event.getStoreCode());
		row.setChannelCode(event.getChannelCode());
		row.setAmount(event.getAmount());
		row.setOccurTime(event.getOccurTime());
		row.setConsented(Objects.equals(event.getConsentStatus(), CrmConstants.CONSENT_GRANTED) ? 1 : 0);
		row.setAnonymized(event.getAnonymized());
		return row;
	}

	private BehaviorConsentVO toVO(BehaviorConsent consent, int anonymizedEventCount) {
		BehaviorConsentVO vo = new BehaviorConsentVO();
		vo.setId(consent.getId());
		vo.setMemberId(consent.getMemberId());
		vo.setConsentStatus(consent.getConsentStatus());
		vo.setPurpose(consent.getPurpose());
		vo.setSource(consent.getSource());
		vo.setRemark(consent.getRemark());
		vo.setAnonymizedEventCount(anonymizedEventCount);
		vo.setCreateTime(consent.getCreateTime());
		return vo;
	}

}