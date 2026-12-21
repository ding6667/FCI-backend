package com.fci.art.service.impl;

import com.fci.art.dto.ChangeLogDtos.ChangeLogQuery;
import com.fci.art.dto.ChangeLogDtos.ChangeLogVO;
import com.fci.art.entity.TArtChangeLog;
import com.fci.art.repository.ArtChangeLogRepository;
import com.fci.art.security.OperatorContext;
import com.fci.art.service.ArtChangeLogService;
import com.fci.common.api.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ArtChangeLogServiceImpl implements ArtChangeLogService {

	private static final String OPERATOR_TYPE_EMPLOYEE = "EMPLOYEE";

	private final ArtChangeLogRepository changeLogRepository;

	@Override
	public void record(String bizType, Long bizId, Long refSkuId, String fieldName, String beforeValue,
			String afterValue, String remark) {
		TArtChangeLog log = new TArtChangeLog();
		log.setBizType(bizType);
		log.setBizId(bizId);
		log.setRefSkuId(refSkuId);
		log.setFieldName(fieldName);
		log.setBeforeValue(truncate(beforeValue));
		log.setAfterValue(truncate(afterValue));
		log.setOperatorEmpId(OperatorContext.currentEmpId());
		log.setOperatorType(OPERATOR_TYPE_EMPLOYEE);
		log.setChangeTime(LocalDateTime.now());
		log.setRemark(remark);
		log.setIsDeleted(0);
		changeLogRepository.save(log);
	}

	@Override
	public void recordDiff(String bizType, Long bizId, Long refSkuId, Map<String, Object> before,
			Map<String, Object> after, String remark) {
		if (after == null) {
			return;
		}
		for (Map.Entry<String, Object> entry : after.entrySet()) {
			String field = entry.getKey();
			String afterVal = toStr(entry.getValue());
			String beforeVal = toStr(before == null ? null : before.get(field));
			if (!Objects.equals(beforeVal, afterVal)) {
				record(bizType, bizId, refSkuId, field, beforeVal, afterVal, remark);
			}
		}
	}

	@Override
	public PageResult<ChangeLogVO> query(ChangeLogQuery query) {
		long current = query.getCurrent() <= 0 ? 1 : query.getCurrent();
		long size = query.getSize() <= 0 ? 10 : query.getSize();
		Pageable pageable = PageRequest.of((int) current - 1, (int) size);
		Page<TArtChangeLog> page = changeLogRepository.query(
				org.springframework.util.StringUtils.hasText(query.getBizType()) ? query.getBizType() : null,
				query.getBizId(), query.getRefSkuId(), query.getOperatorEmpId(), query.getStartTime(),
				query.getEndTime(), pageable);
		return PageResult.of(page.getContent().stream().map(this::toVO).toList(), page.getTotalElements(),
				current, size);
	}

	private ChangeLogVO toVO(TArtChangeLog log) {
		ChangeLogVO vo = new ChangeLogVO();
		vo.setId(log.getId());
		vo.setBizType(log.getBizType());
		vo.setBizId(log.getBizId());
		vo.setRefSkuId(log.getRefSkuId());
		vo.setFieldName(log.getFieldName());
		vo.setBeforeValue(log.getBeforeValue());
		vo.setAfterValue(log.getAfterValue());
		vo.setOperatorEmpId(log.getOperatorEmpId());
		vo.setOperatorType(log.getOperatorType());
		vo.setChangeTime(log.getChangeTime());
		vo.setRemark(log.getRemark());
		return vo;
	}

	private String toStr(Object value) {
		return value == null ? null : String.valueOf(value);
	}

	private String truncate(String value) {
		if (value == null) {
			return null;
		}
		return value.length() > 500 ? value.substring(0, 500) : value;
	}

}