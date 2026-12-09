package com.fci.oms.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.oms.constant.OmsConstants;
import com.fci.oms.dto.PickSubmitCmd;
import com.fci.oms.dto.PickTaskVO;
import com.fci.oms.entity.TOrder;
import com.fci.oms.entity.TOrderItem;
import com.fci.oms.entity.TOrderStatusLog;
import com.fci.oms.entity.TPickTask;
import com.fci.oms.repository.OrderItemRepository;
import com.fci.oms.repository.OrderRepository;
import com.fci.oms.repository.OrderStatusLogRepository;
import com.fci.oms.repository.PickTaskRepository;
import com.fci.oms.security.OperatorContext;
import com.fci.oms.service.PickTaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * 拣货与复核实现（REQ-ORDER-006、UC-OMS-005、BR-19 称重补差、BR-29 缺货挂起）。
 *
 * <p>
 * 拣货路径按陈列位生成与等价替换推荐（BR-11）依赖 ART 商品域陈列位数据，TODO 占位。
 * </p>
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class PickTaskServiceImpl implements PickTaskService {

	/** 元/500g → 元/kg 换算系数。 */
	private static final BigDecimal KG_TO_JIN = BigDecimal.valueOf(2);

	private final PickTaskRepository pickTaskRepository;

	private final OrderRepository orderRepository;

	private final OrderItemRepository orderItemRepository;

	private final OrderStatusLogRepository orderStatusLogRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void start(String taskNo, Long pickerEmpId) {
		TPickTask task = requireTask(taskNo);
		if (task.getStatus() != OmsConstants.PICK_WAIT) {
			throw new BizException(OmsConstants.ERR_PICK_STATUS_INVALID, "仅待拣任务可开始：" + task.getStatus());
		}
		TOrder order = orderRepository.findById(task.getOrderId())
			.orElseThrow(() -> new BizException(OmsConstants.ERR_ORDER_NOT_FOUND, "订单不存在：" + task.getOrderId()));
		task.setStatus(OmsConstants.PICK_PICKING);
		task.setPickerEmpId(pickerEmpId);
		task.setStartTime(Instant.now());
		task.setUpdateTime(Instant.now());
		// TODO(ART 商品域)：按陈列位生成拣货路径（t_shelf_position）
		pickTaskRepository.save(task);
		order.setStatus(OmsConstants.ORDER_PICKING);
		order.setUpdateTime(Instant.now());
		orderRepository.save(order);
		appendLog(order, OmsConstants.ORDER_WAIT_PICK, OmsConstants.ORDER_PICKING, "PICK_START", (byte) 2,
				pickerEmpId, taskNo);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public PickTaskVO submit(String taskNo, PickSubmitCmd cmd) {
		TPickTask task = requireTask(taskNo);
		if (task.getStatus() != OmsConstants.PICK_PICKING) {
			throw new BizException(OmsConstants.ERR_PICK_STATUS_INVALID, "仅拣货中任务可提交：" + task.getStatus());
		}
		TOrder order = orderRepository.findById(task.getOrderId())
			.orElseThrow(() -> new BizException(OmsConstants.ERR_ORDER_NOT_FOUND, "订单不存在：" + task.getOrderId()));
		List<TOrderItem> items = orderItemRepository.findByOrderId(order.getId());

		boolean shortage = false;
		BigDecimal diffAmount = BigDecimal.ZERO;
		for (PickSubmitCmd.PickLineCmd line : cmd.getLines()) {
			TOrderItem item = items.stream().filter(i -> i.getId().equals(line.getOrderItemId())).findFirst()
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_400, "明细行不存在：" + line.getOrderItemId()));
			if (Boolean.TRUE.equals(line.getShortage())) {
				shortage = true;
				continue;
			}
			if (item.getWeighType() == OmsConstants.WEIGH_BY_WEIGHT && line.getNetWeight() != null) {
				item.setNetWeight(line.getNetWeight());
				item.setTareWeight(line.getTareWeight());
				BigDecimal est = item.getEstNetWeight() == null ? item.getQty() : item.getEstNetWeight();
				BigDecimal weightDiff = est.subtract(line.getNetWeight());
				BigDecimal lineDiff = weightDiff.multiply(KG_TO_JIN).multiply(item.getUnitPrice())
					.setScale(2, RoundingMode.HALF_UP);
				diffAmount = diffAmount.add(lineDiff);
				item.setPayAmount(item.getPayAmount().add(lineDiff));
				item.setUpdateTime(Instant.now());
				orderItemRepository.save(item);
			}
		}

		task.setCheckerEmpId(cmd.getCheckerEmpId());
		task.setReweighDiffAmount(diffAmount);
		task.setUpdateTime(Instant.now());
		if (shortage) {
			// BR-29：缺货挂起，等待等价替换（BR-11 授权替换）
			task.setShortageFlag((byte) 1);
			task.setShortageJson(toShortageJson(cmd));
			task.setStatus(OmsConstants.PICK_SHORTAGE);
			pickTaskRepository.save(task);
			// TODO(ART 商品域)：按等级要求推荐等价替换 SKU；顾客确认后回填 replace_sku_id
			return toVO(task);
		}
		if (diffAmount.abs().compareTo(BigDecimal.ZERO) > 0) {
			// BR-19：补差超过阈值须顾客确认
			BigDecimal threshold = order.getGoodsAmount()
				.multiply(BigDecimal.valueOf(OmsConstants.REWEIGH_CONFIRM_PERCENT))
				.divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
			if (diffAmount.abs().compareTo(threshold) > 0) {
				task.setNeedCustomerConfirm((byte) 1);
				task.setStatus(OmsConstants.PICK_WAIT_CONFIRM);
				pickTaskRepository.save(task);
				appendLog(order, order.getStatus(), order.getStatus(), "REWEIGH_WAIT_CONFIRM", (byte) 2,
						OperatorContext.currentEmpId(), "diff=" + diffAmount);
				return toVO(task);
			}
		}
		finishPick(task, order);
		return toVO(task);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void confirmDiff(String taskNo) {
		TPickTask task = requireTask(taskNo);
		if (task.getStatus() != OmsConstants.PICK_WAIT_CONFIRM) {
			throw new BizException(OmsConstants.ERR_PICK_STATUS_INVALID, "仅待顾客确认任务可继续：" + task.getStatus());
		}
		TOrder order = orderRepository.findById(task.getOrderId())
			.orElseThrow(() -> new BizException(OmsConstants.ERR_ORDER_NOT_FOUND, "订单不存在：" + task.getOrderId()));
		task.setNeedCustomerConfirm((byte) 0);
		finishPick(task, order);
	}

	private void finishPick(TPickTask task, TOrder order) {
		task.setStatus(OmsConstants.PICK_REVIEWED);
		task.setFinishTime(Instant.now());
		task.setUpdateTime(Instant.now());
		pickTaskRepository.save(task);
		byte from = order.getStatus();
		byte to = order.getOrderType() == OmsConstants.ORDER_TYPE_SELF_PICKUP
				? OmsConstants.ORDER_WAIT_SELF_PICKUP : OmsConstants.ORDER_DELIVERING;
		if (to == OmsConstants.ORDER_WAIT_SELF_PICKUP && StrUtil.isBlank(order.getPickupCode())) {
			order.setPickupCode(String.format("%06d", new java.util.Random().nextInt(1000000)));
		}
		order.setStatus(to);
		order.setUpdateTime(Instant.now());
		orderRepository.save(order);
		appendLog(order, from, to, "PICK_REVIEWED", (byte) 2, OperatorContext.currentEmpId(), task.getTaskNo());
	}

	@Override
	public PickTaskVO getByTaskNo(String taskNo) {
		return toVO(requireTask(taskNo));
	}

	@Override
	public List<PickTaskVO> listByOrder(Long orderId) {
		return pickTaskRepository.findByOrderId(orderId).stream().map(this::toVO).toList();
	}

	@Override
	public Page<PickTaskVO> list(Long storeId, Byte status, int page, int size) {
		PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.max(size, 1),
				Sort.by(Sort.Direction.DESC, "createTime"));
		Page<TPickTask> data;
		if (storeId != null && status != null) {
			data = pickTaskRepository.findByStoreIdAndStatus(storeId, status, pageRequest);
		}
		else if (storeId != null) {
			data = pickTaskRepository.findByStoreId(storeId, pageRequest);
		}
		else if (status != null) {
			data = pickTaskRepository.findByStatus(status, pageRequest);
		}
		else {
			data = pickTaskRepository.findAll(pageRequest);
		}
		return data.map(this::toVO);
	}

	private TPickTask requireTask(String taskNo) {
		if (StrUtil.isBlank(taskNo)) {
			throw new BizException(ErrorCode.COMMON_400, "拣货任务号不能为空");
		}
		return pickTaskRepository.findByTaskNo(taskNo)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "拣货任务不存在：" + taskNo));
	}

	private String toShortageJson(PickSubmitCmd cmd) {
		List<String> parts = new ArrayList<>();
		for (PickSubmitCmd.PickLineCmd line : cmd.getLines()) {
			if (Boolean.TRUE.equals(line.getShortage())) {
				parts.add("{\"orderItemId\":" + line.getOrderItemId() + ",\"remark\":\""
						+ StrUtil.nullToEmpty(line.getShortageRemark()) + "\"}");
			}
		}
		return "[" + String.join(",", parts) + "]";
	}

	private void appendLog(TOrder order, Byte from, Byte to, String event, Byte operatorType, Long operatorId,
			String remark) {
		TOrderStatusLog logEntry = new TOrderStatusLog();
		logEntry.setOrderId(order.getId());
		logEntry.setOrderNo(order.getOrderNo());
		logEntry.setFromStatus(from);
		logEntry.setToStatus(to);
		logEntry.setEvent(event);
		logEntry.setOperatorType(operatorType);
		logEntry.setOperatorId(operatorId);
		logEntry.setRemark(remark);
		logEntry.setCreateTime(Instant.now());
		orderStatusLogRepository.save(logEntry);
	}

	private PickTaskVO toVO(TPickTask task) {
		PickTaskVO vo = new PickTaskVO();
		vo.setId(task.getId());
		vo.setTaskNo(task.getTaskNo());
		vo.setOrderId(task.getOrderId());
		vo.setStoreId(task.getStoreId());
		vo.setPickerEmpId(task.getPickerEmpId());
		vo.setCheckerEmpId(task.getCheckerEmpId());
		vo.setWaveNo(task.getWaveNo());
		vo.setPickRoute(task.getPickRoute());
		vo.setShortageFlag(task.getShortageFlag());
		vo.setShortageJson(task.getShortageJson());
		vo.setReweighDiffAmount(task.getReweighDiffAmount());
		vo.setNeedCustomerConfirm(task.getNeedCustomerConfirm());
		vo.setStartTime(task.getStartTime());
		vo.setFinishTime(task.getFinishTime());
		vo.setStatus(task.getStatus());
		vo.setCreateTime(task.getCreateTime());
		return vo;
	}

}
