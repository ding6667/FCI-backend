package com.fci.employee.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fci.employee.dto.OperationLogCmd;
import com.fci.employee.dto.OperationLogQuery;
import com.fci.employee.dto.OperationLogVO;
import com.fci.employee.entity.OperationLog;
import com.fci.employee.mapper.OperationLogMapper;
import com.fci.employee.service.OperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import java.util.List;

/**
 * 操作审计实现，契约见 C-LOG@1。
 *
 * @author employee-system
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OperationLogServiceImpl implements OperationLogService {


	private static final int DEFAULT_OPERATOR_TYPE = 1;

	private final OperationLogMapper operationLogMapper;

	@Override
	public void record(OperationLogCmd cmd) {
		if (cmd == null) {
			return;
		}
		try {
			OperationLog entity = new OperationLog();
			entity.setOperatorEmpId(cmd.getOperatorEmpId());
			entity.setOperatorType(cmd.getOperatorType() == null ? DEFAULT_OPERATOR_TYPE : cmd.getOperatorType());
			entity.setModule(cmd.getModule());
			entity.setAction(cmd.getAction());
			entity.setTargetType(cmd.getTargetType());
			entity.setTargetId(cmd.getTargetId());
			entity.setBeforeJson(cmd.getBeforeJson());
			entity.setAfterJson(cmd.getAfterJson());
			entity.setClientIp(StringUtils.isNotBlank(cmd.getClientIp()) ? cmd.getClientIp() : resolveClientIp());
			operationLogMapper.insert(entity);
		}
		catch (Exception ex) {
			// 审计降级：流水写入失败不得影响主业务，仅记录错误日志
			log.error("操作审计写入失败 module={} action={} targetType={} targetId={}", cmd.getModule(), cmd.getAction(),
					cmd.getTargetType(), cmd.getTargetId(), ex);
		}
	}

	@Override
	public Page<OperationLogVO> pageLogs(OperationLogQuery query) {
		OperationLogQuery condition = query == null ? new OperationLogQuery() : query;
		LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<>();
		wrapper.eq(StringUtils.isNotBlank(condition.getModule()), OperationLog::getModule, condition.getModule())
			.eq(StringUtils.isNotBlank(condition.getAction()), OperationLog::getAction, condition.getAction())
			.eq(StringUtils.isNotBlank(condition.getTargetType()), OperationLog::getTargetType,
					condition.getTargetType())
			.eq(condition.getTargetId() != null, OperationLog::getTargetId, condition.getTargetId());
		LocalDateTime start = parseStart(condition.getStartTime());
		LocalDateTime end = parseEnd(condition.getEndTime());
		wrapper.ge(start != null, OperationLog::getCreateTime, start)
			.le(end != null, OperationLog::getCreateTime, end)
			.orderByDesc(OperationLog::getCreateTime)
			.orderByDesc(OperationLog::getId);
		Page<OperationLog> page = operationLogMapper.selectPage(condition.toPage(), wrapper);
		Page<OperationLogVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
		List<OperationLogVO> records = page.getRecords().stream().map(this::toVO).toList();
		result.setRecords(records);
		return result;
	}

	private OperationLogVO toVO(OperationLog source) {
		OperationLogVO vo = new OperationLogVO();
		vo.setId(source.getId());
		vo.setOperatorEmpId(source.getOperatorEmpId());
		vo.setOperatorType(source.getOperatorType());
		vo.setModule(source.getModule());
		vo.setAction(source.getAction());
		vo.setTargetType(source.getTargetType());
		vo.setTargetId(source.getTargetId());
		vo.setBeforeJson(source.getBeforeJson());
		vo.setAfterJson(source.getAfterJson());
		vo.setClientIp(source.getClientIp());
		vo.setCreateTime(source.getCreateTime());
		return vo;
	}

	/**
	 * 起始时间：日期型入参取当日 00:00:00。
	 */
	private LocalDateTime parseStart(String text) {
		if (StringUtils.isBlank(text)) {
			return null;
		}
		String value = text.trim();
		try {
			return value.length() == 10 ? LocalDate.parse(value).atStartOfDay()
					: LocalDateTime.parse(value.replace(' ', 'T'));
		}
		catch (RuntimeException ex) {
			throw new IllegalArgumentException("startTime 格式应为 yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss: " + text, ex);
		}
	}

	/**
	 * 结束时间：日期型入参取当日 23:59:59，保证按天查询包含整天。
	 */
	private LocalDateTime parseEnd(String text) {
		if (StringUtils.isBlank(text)) {
			return null;
		}
		String value = text.trim();
		try {
			return value.length() == 10 ? LocalDate.parse(value).atTime(LocalTime.of(23, 59, 59))
					: LocalDateTime.parse(value.replace(' ', 'T'));
		}
		catch (RuntimeException ex) {
			throw new IllegalArgumentException("endTime 格式应为 yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss: " + text, ex);
		}
	}

	private String resolveClientIp() {
		RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
		if (!(attributes instanceof ServletRequestAttributes servletAttributes)) {
			return null;
		}
		HttpServletRequest request = servletAttributes.getRequest();
		String[] headers = { "X-Forwarded-For", "X-Real-IP", "Proxy-Client-IP", "WL-Proxy-Client-IP" };
		for (String header : headers) {
			String value = request.getHeader(header);
			if (StringUtils.isNotBlank(value) && !"unknown".equalsIgnoreCase(value)) {
				int comma = value.indexOf(',');
				return (comma > 0 ? value.substring(0, comma) : value).trim();
			}
		}
		return request.getRemoteAddr();
	}

}