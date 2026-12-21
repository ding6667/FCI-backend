package com.fci.stk.service.impl;

import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.stk.dto.cmd.RecallCreateCmd;
import com.fci.stk.dto.vo.RecallVO;
import com.fci.stk.entity.TBatch;
import com.fci.stk.entity.TBatchFreeze;
import com.fci.stk.entity.TRecall;
import com.fci.stk.repository.BatchFreezeRepository;
import com.fci.stk.repository.BatchRepository;
import com.fci.stk.repository.RecallRepository;
import com.fci.stk.security.OperatorContext;
import com.fci.stk.service.RecallService;
import com.fci.stk.service.contract.BatchLifecycleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 批次隔离与召回实现（INV-007）。
 *
 * <p>创建召回：定位批次 → 复用「批次受影响订单清单」统计受影响订单数 → 将同批次号各批次
 * 置为停售(3)并落批次冻结记录 → 落召回任务。状态机：0待处理→1处理中→2已完成，未终结可→3已关闭。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecallServiceImpl implements RecallService {

	private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

	private static final byte BATCH_STATUS_STOP_SALE = 3;

	private static final int STATUS_PENDING = 0;

	private static final int STATUS_PROCESSING = 1;

	private static final int STATUS_DONE = 2;

	private static final int STATUS_CLOSED = 3;

	private static final int FREEZE_ON = 1;

	private final RecallRepository recallRepository;

	private final BatchFreezeRepository batchFreezeRepository;

	private final BatchRepository batchRepository;

	private final BatchLifecycleService batchLifecycleService;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public RecallVO create(RecallCreateCmd cmd) {
		TBatch batch = resolveBatch(cmd);
		String batchNo = batch.getBatchNo();
		int affectedOrderCount = 0;
		try {
			affectedOrderCount = batchLifecycleService.listAffectedOrders(batchNo).size();
		}
		catch (RuntimeException ex) {
			log.warn("统计批次受影响订单失败，按0处理 batchNo={}", batchNo, ex);
		}
		LocalDateTime now = LocalDateTime.now();
		Long operator = cmd.getOperatorEmpId() != null ? cmd.getOperatorEmpId() : OperatorContext.currentEmpId();

		TRecall recall = new TRecall();
		recall.setRecallNo(genRecallNo());
		recall.setBatchId(batch.getId());
		recall.setBatchNo(batchNo);
		recall.setSkuId(batch.getSkuId());
		recall.setStoreId(batch.getStoreId());
		recall.setReason(cmd.getReason());
		recall.setStatus(STATUS_PENDING);
		recall.setAffectedOrderCount(affectedOrderCount);
		recall.setOperatorEmpId(operator);
		recall.setRemark(cmd.getRemark());
		recall.setIsDeleted(0);
		recallRepository.save(recall);

		List<TBatch> sameBatch = batchRepository.findAllByBatchNo(batchNo);
		if (sameBatch.isEmpty()) {
			sameBatch = List.of(batch);
		}
		for (TBatch b : sameBatch) {
			b.setStatus(BATCH_STATUS_STOP_SALE);
			b.setUpdateTime(now);
			batchRepository.save(b);

			TBatchFreeze freeze = new TBatchFreeze();
			freeze.setRecallId(recall.getId());
			freeze.setBatchId(b.getId());
			freeze.setBatchNo(b.getBatchNo());
			freeze.setFreezeStatus(FREEZE_ON);
			freeze.setReason(cmd.getReason());
			freeze.setOperatorEmpId(operator);
			freeze.setFreezeTime(now);
			freeze.setIsDeleted(0);
			batchFreezeRepository.save(freeze);
		}
		return toVO(recall);
	}

	@Override
	public RecallVO getByNo(String recallNo) {
		return toVO(requireRecall(recallNo));
	}

	@Override
	public List<RecallVO> list(Long storeId, Integer status) {
		List<TRecall> data;
		if (storeId != null && status != null) {
			data = recallRepository.findByStoreIdAndStatusOrderByIdDesc(storeId, status);
		}
		else if (storeId != null) {
			data = recallRepository.findByStoreIdOrderByIdDesc(storeId);
		}
		else {
			data = recallRepository.findAllByOrderByIdDesc();
		}
		return data.stream().map(this::toVO).toList();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public RecallVO advance(String recallNo, Integer targetStatus) {
		if (targetStatus == null) {
			throw new BizException(ErrorCode.COMMON_400, "目标状态不能为空");
		}
		TRecall recall = requireRecall(recallNo);
		int from = recall.getStatus() == null ? STATUS_PENDING : recall.getStatus();
		boolean allowed;
		if (targetStatus == STATUS_CLOSED) {
			allowed = from != STATUS_CLOSED;
		}
		else if (targetStatus == STATUS_PROCESSING) {
			allowed = from == STATUS_PENDING;
		}
		else if (targetStatus == STATUS_DONE) {
			allowed = from == STATUS_PROCESSING;
		}
		else {
			allowed = false;
		}
		if (!allowed) {
			throw new BizException(ErrorCode.COMMON_409, "召回状态不允许从 " + from + " 推进到 " + targetStatus);
		}
		recall.setStatus(targetStatus);
		recallRepository.save(recall);
		return toVO(recall);
	}

	private TBatch resolveBatch(RecallCreateCmd cmd) {
		if (cmd.getBatchId() != null) {
			return batchRepository.findById(cmd.getBatchId())
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "批次不存在：" + cmd.getBatchId()));
		}
		if (StringUtils.hasText(cmd.getBatchNo())) {
			return batchRepository.findByBatchNo(cmd.getBatchNo().trim())
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "批次不存在：" + cmd.getBatchNo()));
		}
		throw new BizException(ErrorCode.COMMON_400, "批次ID与批次号不能同时为空");
	}

	private TRecall requireRecall(String recallNo) {
		if (!StringUtils.hasText(recallNo)) {
			throw new BizException(ErrorCode.COMMON_400, "召回单号不能为空");
		}
		return recallRepository.findByRecallNo(recallNo)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "召回任务不存在：" + recallNo));
	}

	private String genRecallNo() {
		return "RL" + LocalDateTime.now().format(NO_FMT) + String.format("%03d",
				ThreadLocalRandom.current().nextInt(1000));
	}

	private RecallVO toVO(TRecall recall) {
		RecallVO vo = new RecallVO();
		vo.setId(recall.getId());
		vo.setRecallNo(recall.getRecallNo());
		vo.setBatchId(recall.getBatchId());
		vo.setBatchNo(recall.getBatchNo());
		vo.setSkuId(recall.getSkuId());
		vo.setStoreId(recall.getStoreId());
		vo.setReason(recall.getReason());
		vo.setStatus(recall.getStatus());
		vo.setAffectedOrderCount(recall.getAffectedOrderCount());
		vo.setOperatorEmpId(recall.getOperatorEmpId());
		vo.setRemark(recall.getRemark());
		vo.setCreateTime(recall.getCreateTime());
		vo.setUpdateTime(recall.getUpdateTime());
		return vo;
	}

}