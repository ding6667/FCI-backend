package com.fci.oms.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.fin.dto.PaymentDtos.FinRefundCmd;
import com.fci.oms.constant.OmsConstants;
import com.fci.oms.dto.PickSubmitCmd;
import com.fci.oms.dto.PickTaskVO;
import com.fci.oms.dto.ShortageReportCmd;
import com.fci.oms.dto.ShortageSubstituteCmd;
import com.fci.oms.dto.SubstituteVO;
import com.fci.oms.entity.TOrder;
import com.fci.oms.entity.TOrderItem;
import com.fci.oms.entity.TOrderStatusLog;
import com.fci.oms.entity.TOrderSubstitute;
import com.fci.oms.entity.TPickTask;
import com.fci.oms.remote.FinRemoteClient;
import com.fci.oms.repository.OrderItemRepository;
import com.fci.oms.repository.OrderRepository;
import com.fci.oms.repository.OrderStatusLogRepository;
import com.fci.oms.repository.OrderSubstituteRepository;
import com.fci.oms.repository.PickTaskRepository;
import com.fci.oms.security.OperatorContext;
import com.fci.oms.service.PickTaskService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 拣货与复核实现（REQ-ORDER-006、UC-OMS-005、BR-01 舍入、BR-19 称重补差、BR-29 缺货挂起）。
 *
 * <p>
 * 复秤补差按 BR-02「净重 = 毛重 − 皮重」与 BR-01「散称金额按 0.01 元舍入」重算行实付，遵循
 * BR-19「多退少不补」：实际少于预估则原路退差额，实际多于预估不追加收款仅记录；差额退款委托
 * FIN 支付域（{@link FinRemoteClient#refund}）。复秤偏差超阈值时转顾客确认；偏差过大触发人工
 * 改重流程，STORE 侧不可达时降级记录。拣货路径推荐（BR-11）与等价替换（BR-29）依赖 ART 商品域，TODO 占位。
 * </p>
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class PickTaskServiceImpl implements PickTaskService {

	private static final Logger log = LoggerFactory.getLogger(PickTaskServiceImpl.class);

	/** 计价换算：净重单位 kg，单价单位元/500g（DI-07），1kg = 2×500g，故金额 = 净重×2×单价，此 2 为单位换算非金额翻倍。 */
	private static final BigDecimal KG_TO_JIN = BigDecimal.valueOf(2);

	private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

	/** BR-19：复秤偏差超过该比例（%）须顾客确认。 */
	private static final int REWEIGH_CONFIRM_PERCENT = OmsConstants.REWEIGH_CONFIRM_PERCENT;

	/** 复秤偏差超过该比例（%）视为称重异常，需人工改重（STORE）后方可改单。 */
	private static final int REWEIGH_MANUAL_PERCENT = 10;

	private final PickTaskRepository pickTaskRepository;

	private final OrderRepository orderRepository;

	private final OrderItemRepository orderItemRepository;

	private final OrderStatusLogRepository orderStatusLogRepository;

	private final OrderSubstituteRepository orderSubstituteRepository;

	private final FinRemoteClient finRemoteClient;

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
		BigDecimal refundTotal = BigDecimal.ZERO;
		BigDecimal absorbedTotal = BigDecimal.ZERO;
		BigDecimal maxDeviationPercent = BigDecimal.ZERO;
		List<ReweighLine> reweighLines = new ArrayList<>();

		for (PickSubmitCmd.PickLineCmd line : cmd.getLines()) {
			TOrderItem item = items.stream().filter(i -> i.getId().equals(line.getOrderItemId())).findFirst()
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_400, "明细行不存在：" + line.getOrderItemId()));
			if (Boolean.TRUE.equals(line.getShortage())) {
				shortage = true;
				continue;
			}
			if (item.getWeighType() == OmsConstants.WEIGH_BY_WEIGHT && line.getNetWeight() != null) {
				BigDecimal net = line.getNetWeight();
				BigDecimal estNet = item.getEstNetWeight() == null ? item.getQty() : item.getEstNetWeight();
				BigDecimal estAmount = weighAmount(estNet, item.getUnitPrice());
				BigDecimal actualAmount = weighAmount(net, item.getUnitPrice());
				BigDecimal delta = actualAmount.subtract(estAmount);
				if (delta.signum() < 0) {
					// 实际少于预估（原多收）：差额原路退客
					refundTotal = refundTotal.add(delta.negate());
				}
				else if (delta.signum() > 0) {
					// 实际多于预估（原少收）：多退少不补，不追加收款，仅记录
					absorbedTotal = absorbedTotal.add(delta);
				}
				if (estAmount.signum() != 0) {
					BigDecimal deviation = delta.abs().multiply(HUNDRED)
						.divide(estAmount, 2, RoundingMode.HALF_UP);
					if (deviation.compareTo(maxDeviationPercent) > 0) {
						maxDeviationPercent = deviation;
					}
				}
				reweighLines.add(new ReweighLine(item, net, line.getTareWeight(), actualAmount, estAmount, delta));
			}
		}

		task.setCheckerEmpId(cmd.getCheckerEmpId());
		task.setReweighDiffAmount(refundTotal.subtract(absorbedTotal).setScale(2, RoundingMode.HALF_UP));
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

		BigDecimal manualThreshold = BigDecimal.valueOf(REWEIGH_MANUAL_PERCENT);
		if (maxDeviationPercent.compareTo(manualThreshold) > 0) {
			if (cmd.getApprovalId() == null) {
				// 偏差超阈值且无审批：触发人工改重流程，STORE 侧不可达降级记录，暂不改单不退款
				degradeManualReweigh(task, order, maxDeviationPercent);
				task.setNeedCustomerConfirm((byte) 1);
				task.setStatus(OmsConstants.PICK_WAIT_CONFIRM);
				pickTaskRepository.save(task);
				appendLog(order, order.getStatus(), order.getStatus(), "REWEIGH_NEED_MANUAL_REWEIGH", (byte) 2,
						OperatorContext.currentEmpId(), "deviation=" + maxDeviationPercent + "%");
				return toVO(task);
			}
			// 有审批编号视为人工改重已授权，按复秤结果直接改
			applyReweigh(task, order, reweighLines, refundTotal, absorbedTotal);
			appendLog(order, order.getStatus(), order.getStatus(), "MANUAL_REWEIGH_APPROVED", (byte) 2,
					OperatorContext.currentEmpId(),
					"approvalId=" + cmd.getApprovalId() + ",deviation=" + maxDeviationPercent + "%");
			finishPick(task, order);
			return toVO(task);
		}

		applyReweigh(task, order, reweighLines, refundTotal, absorbedTotal);

		if (maxDeviationPercent.compareTo(BigDecimal.valueOf(REWEIGH_CONFIRM_PERCENT)) > 0) {
			// BR-19：偏差超确认阈值须顾客确认后继续流转（金额已按多退少不补回写）
			task.setNeedCustomerConfirm((byte) 1);
			task.setStatus(OmsConstants.PICK_WAIT_CONFIRM);
			pickTaskRepository.save(task);
			appendLog(order, order.getStatus(), order.getStatus(), "REWEIGH_WAIT_CONFIRM", (byte) 2,
					OperatorContext.currentEmpId(), "diff=" + task.getReweighDiffAmount()
							+ ",deviation=" + maxDeviationPercent + "%");
			return toVO(task);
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

	@Override
	@Transactional(rollbackFor = Exception.class)
	public PickTaskVO reportShortage(String taskNo, ShortageReportCmd cmd) {
		TPickTask task = requireTask(taskNo);
		if (task.getStatus() != OmsConstants.PICK_PICKING && task.getStatus() != OmsConstants.PICK_SHORTAGE) {
			throw new BizException(OmsConstants.ERR_PICK_STATUS_INVALID,
					"仅拣货中或缺货挂起任务可上报缺货：" + task.getStatus());
		}
		List<String> parts = new ArrayList<>();
		for (ShortageReportCmd.ShortageLine line : cmd.getLines()) {
			parts.add("{\"orderItemId\":" + line.getOrderItemId() + ",\"remark\":\""
					+ StrUtil.nullToEmpty(line.getShortageRemark()) + "\"}");
		}
		task.setShortageFlag((byte) 1);
		task.setShortageJson("[" + String.join(",", parts) + "]");
		task.setStatus(OmsConstants.PICK_SHORTAGE);
		task.setUpdateTime(Instant.now());
		pickTaskRepository.save(task);
		TOrder order = orderRepository.findById(task.getOrderId()).orElse(null);
		if (order != null) {
			appendLog(order, order.getStatus(), order.getStatus(), "PICK_SHORTAGE_REPORT", (byte) 2,
					OperatorContext.currentEmpId(), "lines=" + cmd.getLines().size());
		}
		return toVO(task);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public List<SubstituteVO> substitute(String taskNo, ShortageSubstituteCmd cmd) {
		TPickTask task = requireTask(taskNo);
		if (task.getStatus() != OmsConstants.PICK_SHORTAGE) {
			throw new BizException(OmsConstants.ERR_PICK_STATUS_INVALID, "仅缺货挂起任务可替换：" + task.getStatus());
		}
		TOrder order = orderRepository.findById(task.getOrderId())
			.orElseThrow(() -> new BizException(OmsConstants.ERR_ORDER_NOT_FOUND, "订单不存在：" + task.getOrderId()));
		List<TOrderItem> items = orderItemRepository.findByOrderId(order.getId());
		List<SubstituteVO> results = new ArrayList<>();
		Instant now = Instant.now();
		for (ShortageSubstituteCmd.SubstituteLine line : cmd.getLines()) {
			TOrderItem item = items.stream().filter(i -> i.getId().equals(line.getOrderItemId())).findFirst()
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_400, "明细行不存在：" + line.getOrderItemId()));
			// 幂等：该明细行已替换则直接复用既有记录，不重复结算
			TOrderSubstitute existing = orderSubstituteRepository.findByOrderItemId(item.getId()).orElse(null);
			if (existing != null) {
				results.add(toSubVO(existing));
				continue;
			}
			BigDecimal originalAmount = nz(item.getPayAmount());
			BigDecimal replaceQty = line.getReplaceQty() != null ? line.getReplaceQty() : defaultQty(item);
			BigDecimal replaceAmount = replaceAmount(item.getWeighType(), replaceQty, line.getReplaceUnitPrice());
			BigDecimal diff = replaceAmount.subtract(originalAmount).setScale(2, RoundingMode.HALF_UP);

			TOrderSubstitute sub = new TOrderSubstitute();
			sub.setSubNo(nextSubNo());
			sub.setTaskNo(taskNo);
			sub.setOrderId(order.getId());
			sub.setOrderItemId(item.getId());
			sub.setOriginalSkuId(item.getSkuId());
			sub.setReplaceSkuId(line.getReplaceSkuId());
			sub.setWeighType(item.getWeighType());
			sub.setQty(replaceQty);
			sub.setOriginalAmount(originalAmount);
			sub.setReplaceUnitPrice(line.getReplaceUnitPrice());
			sub.setReplaceAmount(replaceAmount);
			sub.setDiffAmount(diff);
			sub.setAuthorizeType((byte) (cmd.getAuthorizeType() == null ? OmsConstants.SUB_AUTH_ONLINE
					: cmd.getAuthorizeType().byteValue()));
			sub.setAuthorizeRef(cmd.getAuthorizeRef());
			sub.setOperatorEmpId(OperatorContext.currentEmpId());
			sub.setRemark(cmd.getRemark());
			sub.setCreateTime(now);
			sub.setUpdateTime(now);
			sub.setIsDeleted((byte) 0);

			if (diff.signum() < 0) {
				sub.setSettleType(OmsConstants.SUB_SETTLE_REFUND);
				String refundNo = refundSubstitute(order, sub, diff.negate());
				if (StrUtil.isNotBlank(refundNo)) {
					sub.setSettleStatus(OmsConstants.SUB_STATUS_SUCCESS);
					sub.setSettleRefNo(refundNo);
				}
				else {
					sub.setSettleStatus(OmsConstants.SUB_STATUS_FAILED);
				}
			}
			else if (diff.signum() > 0) {
				// 补收：POS/当面差额收款线下完成，登记补收凭证；在线补差收款需 FIN 补收端点（契约缺口）
				sub.setSettleType(OmsConstants.SUB_SETTLE_CHARGE);
				sub.setSettleStatus(OmsConstants.SUB_STATUS_SUCCESS);
				sub.setSettleRefNo("SUBCHARGE-" + sub.getSubNo());
			}
			else {
				sub.setSettleType(OmsConstants.SUB_SETTLE_NONE);
				sub.setSettleStatus(OmsConstants.SUB_STATUS_SUCCESS);
			}
			orderSubstituteRepository.save(sub);

			item.setReplaceSkuId(line.getReplaceSkuId());
			item.setSubStatus(OmsConstants.ITEM_SUB_REPLACED);
			item.setUnitPrice(line.getReplaceUnitPrice());
			item.setQty(replaceQty);
			item.setPayAmount(replaceAmount);
			item.setUpdateTime(now);
			orderItemRepository.save(item);

			adjustOrderForSubstitute(order, diff, sub.getSettleStatus() == OmsConstants.SUB_STATUS_SUCCESS);
			appendLog(order, order.getStatus(), order.getStatus(), "PICK_SHORTAGE_SUBSTITUTE", (byte) 2,
					OperatorContext.currentEmpId(), "subNo=" + sub.getSubNo() + ",diff=" + diff);
			results.add(toSubVO(sub));
		}
		order.setUpdateTime(now);
		orderRepository.save(order);

		// 全部缺货行均已替换则结束拣货并推进订单，否则保持缺货挂起等待剩余处理
		if (pendingShortageItems(task.getShortageJson()).isEmpty()) {
			task.setShortageFlag((byte) 0);
			finishPick(task, order);
		}
		else {
			task.setUpdateTime(now);
			pickTaskRepository.save(task);
		}
		return results;
	}

	@Override
	public List<SubstituteVO> listSubstitutes(String taskNo) {
		if (StrUtil.isBlank(taskNo)) {
			throw new BizException(ErrorCode.COMMON_400, "拣货任务号不能为空");
		}
		return orderSubstituteRepository.findByTaskNo(taskNo).stream().map(this::toSubVO).toList();
	}

	/** 差额退款：payNo 取订单号，幂等键按替换单号固定；FIN 不可达返回 null 降级为待补偿。 */
	private String refundSubstitute(TOrder order, TOrderSubstitute sub, BigDecimal amount) {
		try {
			FinRefundCmd refundCmd = new FinRefundCmd();
			refundCmd.setPayNo(order.getOrderNo());
			refundCmd.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
			refundCmd.setIdempotentKey("SUB-" + sub.getSubNo());
			String refundNo = finRemoteClient.refund(refundCmd);
			log.info("缺货替换差额退款成功 subNo={} orderNo={} amount={} refundNo={}", sub.getSubNo(),
					order.getOrderNo(), amount, refundNo);
			return refundNo;
		}
		catch (RuntimeException ex) {
			log.warn("缺货替换差额退款调用 FIN 失败，降级待补偿 subNo={} orderNo={} amount={}", sub.getSubNo(),
					order.getOrderNo(), amount, ex);
			return null;
		}
	}

	/** 按差额调整订单金额；结算成功时同步实收（退款冲减、补收增加）。 */
	private void adjustOrderForSubstitute(TOrder order, BigDecimal diff, boolean settled) {
		if (diff.signum() == 0) {
			return;
		}
		order.setGoodsAmount(nz(order.getGoodsAmount()).add(diff).setScale(2, RoundingMode.HALF_UP));
		order.setReceivableAmount(nz(order.getReceivableAmount()).add(diff).setScale(2, RoundingMode.HALF_UP));
		if (settled) {
			order.setReceivedAmount(nz(order.getReceivedAmount()).add(diff).setScale(2, RoundingMode.HALF_UP));
		}
		order.setUpdateTime(Instant.now());
	}

	/** 替换行金额：散称按净重×2×单价，计件按数量×单价（BR-01 舍入到分）。 */
	private BigDecimal replaceAmount(Byte weighType, BigDecimal qty, BigDecimal unitPrice) {
		if (weighType != null && weighType == OmsConstants.WEIGH_BY_WEIGHT) {
			return weighAmount(qty, unitPrice);
		}
		return nz(qty).multiply(nz(unitPrice)).setScale(2, RoundingMode.HALF_UP);
	}

	private BigDecimal defaultQty(TOrderItem item) {
		if (item.getWeighType() != null && item.getWeighType() == OmsConstants.WEIGH_BY_WEIGHT
				&& item.getNetWeight() != null) {
			return item.getNetWeight();
		}
		return nz(item.getQty());
	}

	/** 从缺货 JSON 解析仍未替换的订单明细行ID集合。 */
	private Set<Long> pendingShortageItems(String shortageJson) {
		Set<Long> pending = new LinkedHashSet<>();
		if (StrUtil.isBlank(shortageJson)) {
			return pending;
		}
		Matcher matcher = Pattern.compile("\"orderItemId\"\\s*:\\s*(\\d+)").matcher(shortageJson);
		while (matcher.find()) {
			Long itemId = Long.valueOf(matcher.group(1));
			if (orderSubstituteRepository.findByOrderItemId(itemId).isEmpty()) {
				pending.add(itemId);
			}
		}
		return pending;
	}

	private String nextSubNo() {
		return "SUB" + System.currentTimeMillis()
				+ String.format("%04d", java.util.concurrent.ThreadLocalRandom.current().nextInt(10000));
	}

	private SubstituteVO toSubVO(TOrderSubstitute sub) {
		SubstituteVO vo = new SubstituteVO();
		vo.setSubNo(sub.getSubNo());
		vo.setTaskNo(sub.getTaskNo());
		vo.setOrderId(sub.getOrderId());
		vo.setOrderItemId(sub.getOrderItemId());
		vo.setOriginalSkuId(sub.getOriginalSkuId());
		vo.setReplaceSkuId(sub.getReplaceSkuId());
		vo.setWeighType(sub.getWeighType());
		vo.setQty(sub.getQty());
		vo.setOriginalAmount(sub.getOriginalAmount());
		vo.setReplaceUnitPrice(sub.getReplaceUnitPrice());
		vo.setReplaceAmount(sub.getReplaceAmount());
		vo.setDiffAmount(sub.getDiffAmount());
		vo.setSettleType(sub.getSettleType());
		vo.setSettleStatus(sub.getSettleStatus());
		vo.setSettleRefNo(sub.getSettleRefNo());
		vo.setAuthorizeType(sub.getAuthorizeType());
		vo.setAuthorizeRef(sub.getAuthorizeRef());
		vo.setCreateTime(sub.getCreateTime());
		return vo;
	}

	/**
	 * 将复秤结果回写订单行实付/重量与订单金额，并原路退差额（多退少不补）。
	 */
	private void applyReweigh(TPickTask task, TOrder order, List<ReweighLine> reweighLines, BigDecimal refundTotal,
			BigDecimal absorbedTotal) {
		Instant now = Instant.now();
		for (ReweighLine line : reweighLines) {
			TOrderItem item = line.item();
			// 多退少不补：实付取「实际金额」与「预估金额」较小者，再扣行优惠，按 BR-01 舍入到分
			BigDecimal chargedGross = line.actualAmount().min(line.estAmount());
			BigDecimal payAmount = chargedGross.subtract(nz(item.getDiscountAmount()))
				.max(BigDecimal.ZERO)
				.setScale(2, RoundingMode.HALF_UP);
			item.setNetWeight(line.net());
			item.setTareWeight(line.tare());
			item.setPayAmount(payAmount);
			item.setUpdateTime(now);
			orderItemRepository.save(item);
		}
		if (refundTotal.signum() > 0) {
			order.setGoodsAmount(nz(order.getGoodsAmount()).subtract(refundTotal).setScale(2, RoundingMode.HALF_UP));
			order.setReceivableAmount(nz(order.getReceivableAmount()).subtract(refundTotal)
				.setScale(2, RoundingMode.HALF_UP));
			order.setUpdateTime(now);
			orderRepository.save(order);
			refundToFin(task, order, refundTotal);
		}
		else {
			// 仅少收（不补）或完全一致：补差标记照记，订单金额不变
			order.setUpdateTime(now);
			orderRepository.save(order);
		}
		task.setUpdateTime(now);
		pickTaskRepository.save(task);
	}

	/**
	 * 复秤多收差额原路退款：payNo 取订单号，幂等键按任务号固定以支持重复提交幂等；FIN 不可达降级记录不阻断拣货。
	 */
	private void refundToFin(TPickTask task, TOrder order, BigDecimal amount) {
		try {
			FinRefundCmd refundCmd = new FinRefundCmd();
			refundCmd.setPayNo(order.getOrderNo());
			refundCmd.setAmount(amount);
			refundCmd.setIdempotentKey("REWEIGH-" + task.getTaskNo());
			String refundNo = finRemoteClient.refund(refundCmd);
			log.info("拣货补差原路退款成功 taskNo={} orderNo={} amount={} refundNo={}", task.getTaskNo(),
					order.getOrderNo(), amount, refundNo);
			appendLog(order, order.getStatus(), order.getStatus(), "REWEIGH_REFUND", (byte) 2,
					OperatorContext.currentEmpId(), "amount=" + amount + ",refundNo=" + refundNo);
		}
		catch (RuntimeException ex) {
			log.warn("拣货补差调用 FIN 退款失败，降级记录待补偿 taskNo={} orderNo={} amount={}", task.getTaskNo(),
					order.getOrderNo(), amount, ex);
			appendLog(order, order.getStatus(), order.getStatus(), "REWEIGH_REFUND_FAIL", (byte) 2,
					OperatorContext.currentEmpId(), "amount=" + amount + ",err=" + ex.getMessage());
		}
	}

	/**
	 * 人工改重降级：复秤改重归 STORE 域（SettlementService.manualReweigh 需 weighId + approvalId），
	 * OMS 侧无对应 weighId 且 store-api 未暴露可复用契约，按「不可达降级记录」处理，待人工处理。
	 */
	private void degradeManualReweigh(TPickTask task, TOrder order, BigDecimal deviationPercent) {
		log.warn("复秤偏差 {}% 超阈值，需人工改重；STORE manualReweigh 不可达，降级记录 taskNo={} orderNo={}",
				deviationPercent, task.getTaskNo(), order.getOrderNo());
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

	/** 散称金额 = 净重(kg) × 2（斤/kg 换算）× 单价(元/500g)，按 BR-01 舍入到分。 */
	private BigDecimal weighAmount(BigDecimal net, BigDecimal unitPrice) {
		return nz(net).multiply(KG_TO_JIN).multiply(nz(unitPrice)).setScale(2, RoundingMode.HALF_UP);
	}

	private BigDecimal nz(BigDecimal value) {
		return value == null ? BigDecimal.ZERO : value;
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

	/** 单行复秤计算结果（供两阶段：先算后落库，避免提前改单）。 */
	private record ReweighLine(TOrderItem item, BigDecimal net, BigDecimal tare, BigDecimal actualAmount,
			BigDecimal estAmount, BigDecimal delta) {
	}

}
