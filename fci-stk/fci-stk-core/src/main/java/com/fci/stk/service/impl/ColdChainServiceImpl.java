package com.fci.stk.service.impl;

import com.fci.stk.dto.cmd.ColdChainRecordSaveCmd;
import com.fci.stk.dto.vo.ColdChainRecordVO;
import com.fci.stk.entity.TColdChainRecord;
import com.fci.stk.repository.ColdChainRecordRepository;
import com.fci.stk.service.ColdChainService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 冷链监控实现（INV-009）：默认阈值 温度 0~8℃、湿度 80~95%RH，记录可自带阈值覆盖。
 */
@Service
@RequiredArgsConstructor
public class ColdChainServiceImpl implements ColdChainService {

	private static final BigDecimal DEF_TEMP_MIN = new BigDecimal("0");

	private static final BigDecimal DEF_TEMP_MAX = new BigDecimal("8");

	private static final BigDecimal DEF_HUM_MIN = new BigDecimal("80");

	private static final BigDecimal DEF_HUM_MAX = new BigDecimal("95");

	private final ColdChainRecordRepository coldChainRecordRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long createRecord(ColdChainRecordSaveCmd cmd) {
		BigDecimal tempMin = cmd.getTempMin() != null ? cmd.getTempMin() : DEF_TEMP_MIN;
		BigDecimal tempMax = cmd.getTempMax() != null ? cmd.getTempMax() : DEF_TEMP_MAX;
		BigDecimal humMin = cmd.getHumidityMin() != null ? cmd.getHumidityMin() : DEF_HUM_MIN;
		BigDecimal humMax = cmd.getHumidityMax() != null ? cmd.getHumidityMax() : DEF_HUM_MAX;

		List<String> alertTypes = new ArrayList<>();
		BigDecimal temperature = cmd.getTemperature();
		if (temperature.compareTo(tempMin) < 0) {
			alertTypes.add("TEMP_LOW");
		}
		else if (temperature.compareTo(tempMax) > 0) {
			alertTypes.add("TEMP_HIGH");
		}
		BigDecimal humidity = cmd.getHumidity();
		if (humidity != null) {
			if (humidity.compareTo(humMin) < 0) {
				alertTypes.add("HUMIDITY_LOW");
			}
			else if (humidity.compareTo(humMax) > 0) {
				alertTypes.add("HUMIDITY_HIGH");
			}
		}

		TColdChainRecord record = new TColdChainRecord();
		record.setStoreId(cmd.getStoreId());
		record.setDeviceNo(cmd.getDeviceNo());
		record.setPosition(cmd.getPosition());
		record.setBatchId(cmd.getBatchId());
		record.setSkuId(cmd.getSkuId());
		record.setTemperature(temperature);
		record.setHumidity(humidity);
		record.setTempMin(tempMin);
		record.setTempMax(tempMax);
		record.setHumidityMin(humMin);
		record.setHumidityMax(humMax);
		record.setCollectedAt(cmd.getCollectedAt() != null ? cmd.getCollectedAt() : LocalDateTime.now());
		record.setAlertFlag(alertTypes.isEmpty() ? 0 : 1);
		record.setAlertType(alertTypes.isEmpty() ? null : String.join(",", alertTypes));
		record.setRemark(cmd.getRemark());
		record.setIsDeleted(0);
		coldChainRecordRepository.save(record);
		return record.getId();
	}

	@Override
	public List<ColdChainRecordVO> listRecords(Long storeId, String deviceNo, Long batchId, LocalDateTime start,
			LocalDateTime end) {
		return coldChainRecordRepository
			.query(storeId, StringUtils.hasText(deviceNo) ? deviceNo : null, batchId, start, end)
			.stream().map(this::toVO).toList();
	}

	@Override
	public List<ColdChainRecordVO> listAlerts(Long storeId, LocalDateTime start, LocalDateTime end) {
		return coldChainRecordRepository.queryAlerts(storeId, start, end).stream().map(this::toVO).toList();
	}

	private ColdChainRecordVO toVO(TColdChainRecord record) {
		ColdChainRecordVO vo = new ColdChainRecordVO();
		vo.setId(record.getId());
		vo.setStoreId(record.getStoreId());
		vo.setDeviceNo(record.getDeviceNo());
		vo.setPosition(record.getPosition());
		vo.setBatchId(record.getBatchId());
		vo.setSkuId(record.getSkuId());
		vo.setTemperature(record.getTemperature());
		vo.setHumidity(record.getHumidity());
		vo.setCollectedAt(record.getCollectedAt());
		vo.setAlertFlag(record.getAlertFlag());
		vo.setAlertType(record.getAlertType());
		vo.setRemark(record.getRemark());
		return vo;
	}

}