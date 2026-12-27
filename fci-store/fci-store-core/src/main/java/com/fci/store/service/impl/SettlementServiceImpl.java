package com.fci.store.service.impl;

import com.fci.common.api.ApiResult;
import com.fci.common.exception.BizException;
import com.fci.crm.api.RemoteCrmService;
import com.fci.crm.dto.MemberDtos.MemberSnapshotVO;
import com.fci.employee.api.service.RemoteEmployeeService;
import com.fci.fin.api.RemoteFinService;
import com.fci.fin.dto.PaymentDtos.PayCallbackDTO;
import com.fci.fin.dto.PaymentDtos.PayCreateCmd;
import com.fci.fin.dto.PaymentDtos.PaymentVO;
import com.fci.oms.api.OrderBriefVO;
import com.fci.oms.api.RemoteOrderService;
import com.fci.store.dto.vo.DailySettlementVO;
import com.fci.store.dto.cmd.WeighCmd;
import com.fci.store.dto.vo.WeighingVO;
import com.fci.store.entity.Counter;
import com.fci.store.entity.DailySettlement;
import com.fci.store.entity.ShiftHandover;
import com.fci.store.entity.Store;
import com.fci.store.entity.WeighingRecord;
import com.fci.store.repository.DailySettlementRepository;
import com.fci.store.remote.FinSettlementClient;
import com.fci.store.repository.WeighingRecordRepository;
import com.fci.store.service.SettlementService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class SettlementServiceImpl implements SettlementService {

    private static final DateTimeFormatter NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
    // 计价换算系数：净重单位为 kg，单价单位为元/500g（DI-07），1kg = 2×500g，
    // 故散称金额 = 净重(kg) × 2 × 单价(元/500g)，此处的 2 是单位换算而非金额翻倍（BR-02/PricingService.md）。
    private static final BigDecimal TWO = BigDecimal.valueOf(2);
    private static final BigDecimal LEVEL_ONE_LIMIT = new BigDecimal("0.50");
    private static final BigDecimal LEVEL_TWO_LIMIT = new BigDecimal("5.00");

    // 实收汇总渠道：{FIN 支付渠道编码, 汇总分组}；分组 1=现金 2=微信 3=支付宝 4=平台/其他
    private static final int GROUP_CASH = 1;
    private static final int GROUP_WECHAT = 2;
    private static final int GROUP_ALIPAY = 3;
    private static final int GROUP_PLATFORM = 4;
    private static final int[][] RECEIPT_CHANNELS = {
            {1, GROUP_CASH}, {2, GROUP_WECHAT}, {3, GROUP_ALIPAY},
            {4, GROUP_PLATFORM}, {5, GROUP_PLATFORM}, {6, GROUP_PLATFORM}, {7, GROUP_PLATFORM}
    };

    private final WeighingRecordRepository weighingRecordRepository;
    private final DailySettlementRepository dailySettlementRepository;
    private final RemoteCrmService remoteCrmService;
    private final RemoteOrderService remoteOrderService;
    private final RemoteEmployeeService remoteEmployeeService;
    private final FinSettlementClient finSettlementClient;
    private final RemoteFinService remoteFinService;

    @PersistenceContext
    private EntityManager entityManager;

    @Value("${fci.store.weigh-diff-threshold:5.00}")
    private BigDecimal diffThreshold;

    /**
     * 收银台按会员手机号识别会员，供结算前置展示等级折扣/积分。
     * CRM 不可用或未识别时降级为散客（返回 null），不阻断主流程。
     */
    public MemberSnapshotVO identifyMember(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        try {
            ApiResult<MemberSnapshotVO> result = remoteCrmService.snapshotByPhone(phone);
            if (result != null && ApiResult.SUCCESS_CODE.equals(result.getCode())) {
                return result.getData();
            }
            log.warn("CRM 会员识别未命中，按散客处理 code={}", result == null ? "null" : result.getCode());
        } catch (Exception e) {
            log.warn("CRM 会员识别调用失败，按散客降级: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 依据审批单号向 employee 域查询是否审批通过。
     * 返回 TRUE=已通过、FALSE=未通过/单号为空、null=跨域不可达（由调用方降级处理）。
     */
    private Boolean queryApprovalPassed(Long approvalId) {
        if (approvalId == null) {
            return Boolean.FALSE;
        }
        try {
            ApiResult<Boolean> result = remoteEmployeeService.checkApproved(String.valueOf(approvalId));
            if (result != null && ApiResult.SUCCESS_CODE.equals(result.getCode())) {
                return Boolean.TRUE.equals(result.getData());
            }
            log.warn("审批单校验未命中，降级本地判断 approvalId={} code={}",
                    approvalId, result == null ? "null" : result.getCode());
            return null;
        } catch (Exception e) {
            log.warn("审批单校验不可达，降级本地判断 approvalId={}: {}", approvalId, e.getMessage());
            return null;
        }
    }

    /**
     * 称重前依据订单摘要做非阻断校验；OMS 不可用时仅告警跳过。
     */
    private void verifyOrderBrief(Long orderId) {
        if (orderId == null || orderId <= 0) {
            return;
        }
        try {
            ApiResult<OrderBriefVO> result = remoteOrderService.getOrderBrief(orderId);
            if (result == null || !ApiResult.SUCCESS_CODE.equals(result.getCode()) || result.getData() == null) {
                log.warn("OMS 订单摘要不可用，跳过称重订单校验 orderId={}", orderId);
                return;
            }
            OrderBriefVO brief = result.getData();
            if (brief.getStatus() != null && brief.getStatus().intValue() == 7) {
                log.warn("称重关联订单已取消，仍按流水记录 orderId={}", orderId);
            }
        } catch (Exception e) {
            log.warn("OMS 订单摘要调用失败，跳过称重订单校验 orderId={}: {}", orderId, e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WeighingVO recordWeighing(WeighCmd cmd) {
        BigDecimal gross = nz(cmd.getGrossWeight());
        BigDecimal tare = nz(cmd.getTareWeight());
        if (tare.compareTo(gross) > 0) {
            throw new BizException("STR_002", "皮重大于毛重");
        }
        BigDecimal net = gross.subtract(tare);
        // 散称金额 = 净重(kg) × 单价(元/500g) 换算后的结果，即 net × 2 × unitPrice，按 BR-01 舍入到分。
        BigDecimal calcAmount = net.multiply(TWO).multiply(nz(cmd.getUnitPrice()))
                .setScale(2, RoundingMode.HALF_UP);

        verifyOrderBrief(cmd.getOrderId());

        WeighingRecord record = new WeighingRecord();
        record.setWeighNo(nextWeighNo());
        record.setStore(entityManager.getReference(Store.class, cmd.getStoreId()));
        if (cmd.getCounterId() != null) {
            record.setCounter(entityManager.getReference(Counter.class, cmd.getCounterId()));
        }
        record.setOrderId(cmd.getOrderId());
        record.setSkuId(cmd.getSkuId());
        record.setBatchId(cmd.getBatchId());
        record.setWeighSource(1);
        record.setGrossWeight(gross);
        record.setTareWeight(tare);
        record.setNetWeight(net);
        record.setUnitPrice(nz(cmd.getUnitPrice()));
        record.setCalcAmount(calcAmount);
        record.setDiffAmount(BigDecimal.ZERO);
        record.setDiffFlag(0);
        record.setScaleNo(cmd.getScaleNo());
        record.setOperatorEmpId(cmd.getOperatorEmpId());
        // TODO 跨模块 ART：GET /inner/art/sku/{skuId} → SkuInfo(skuId, skuName, unitPrice, spec)（单价有效性校验降级跳过）
        saveAppend(record);
        // 契约边界（SettlementService.md §1）：挂单场景应回写 t_order_item 的 net_weight / pay_amount。
        // 但 t_order_item 归属 OMS 域，store 库内无此表，RemoteOrderService 亦未提供回写方法，
        // 按「一张表一个主人」不得跨域直写，故此处降级跳过，待 OMS 提供回写契约后再接入。
        return toWeighingVO(record);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal manualReweigh(Long weighId, BigDecimal netWeight, Long approvalId) {
        if (approvalId == null) {
            throw new BizException("STR_003", "手工改重未审批");
        }
        if (Boolean.FALSE.equals(queryApprovalPassed(approvalId))) {
            throw new BizException("STR_003", "手工改重审批未通过");
        }
        WeighingRecord origin = weighingRecordRepository.findById(weighId)
                .orElseThrow(() -> new BizException("COMMON_400", "原称重记录不存在"));
        BigDecimal newNet = nz(netWeight);
        BigDecimal newAmount = newNet.multiply(TWO).multiply(nz(origin.getUnitPrice()))
                .setScale(2, RoundingMode.HALF_UP);

        // 只追加一行 weigh_source=4，原记录永不 UPDATE
        WeighingRecord row = new WeighingRecord();
        row.setWeighNo(nextWeighNo());
        row.setStore(origin.getStore());
        row.setCounter(origin.getCounter());
        row.setOrderId(origin.getOrderId());
        row.setOrderItemId(origin.getOrderItemId());
        row.setSkuId(origin.getSkuId());
        row.setBatchId(origin.getBatchId());
        row.setWeighSource(4);
        row.setGrossWeight(origin.getGrossWeight());
        row.setTareWeight(origin.getTareWeight());
        row.setNetWeight(newNet);
        row.setUnitPrice(origin.getUnitPrice());
        row.setCalcAmount(newAmount);
        BigDecimal diff = nz(origin.getCalcAmount()).subtract(newAmount);
        row.setDiffAmount(diff);
        row.setDiffFlag(diff.abs().compareTo(nz(diffThreshold)) > 0 ? 1 : 0);
        row.setScaleNo(origin.getScaleNo());
        row.setOperatorEmpId(origin.getOperatorEmpId());
        row.setApprovalId(approvalId);
        saveAppend(row);
        return diff;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DailySettlementVO dailySettle(Long storeId, LocalDate bizDate) {
        List<ShiftHandover> handovers = entityManager.createQuery(
                        "select h from ShiftHandover h where h.store.id = :storeId and h.shiftDate = :bizDate",
                        ShiftHandover.class)
                .setParameter("storeId", storeId)
                .setParameter("bizDate", bizDate)
                .getResultList();
        for (ShiftHandover handover : handovers) {
            if (!Integer.valueOf(1).equals(handover.getStatus())) {
                throw new BizException("STR_004", "存在未日结班次");
            }
        }

        // 应缴：各交接班销售额汇总（store 库内真实口径）
        BigDecimal receivable = BigDecimal.ZERO;
        for (ShiftHandover handover : handovers) {
            receivable = receivable.add(nz(handover.getSaleAmount()));
        }

        // 实收：按支付渠道向 FIN 取当日已扣退款净额，单渠道不可达降级跳过（计0）
        ChannelAggregate aggregate = sumReceivedByChannel(storeId, bizDate);
        BigDecimal received = aggregate.total;

        // 订单数：OMS 未提供按门店+营业日统计的契约，取不到记 0
        int orderCount = 0;

        BigDecimal diff = received.subtract(receivable);
        int diffLevel = classifyDiff(diff);

        Long counterId = 0L;
        Long cashierEmpId = 0L;
        DailySettlement settlement = dailySettlementRepository
                .findByStore_IdAndCounterIdAndBizDateAndCashierEmpId(storeId, counterId, bizDate, cashierEmpId)
                .orElseGet(DailySettlement::new);
        settlement.setStore(entityManager.getReference(Store.class, storeId));
        settlement.setCounterId(counterId);
        settlement.setBizDate(bizDate);
        settlement.setOrderCount(orderCount);
        settlement.setReceivableAmount(receivable);
        settlement.setReceivedAmount(received);
        settlement.setCashAmount(aggregate.cash);
        settlement.setWechatAmount(aggregate.wechat);
        settlement.setAlipayAmount(aggregate.alipay);
        settlement.setPlatformAmount(aggregate.platform);
        // FIN 实收已按 (pay_amount - refund_amount) 净额汇总，退款维度不单独再扣，占位 0
        settlement.setRefundAmount(BigDecimal.ZERO);
        settlement.setDiffAmount(diff);
        settlement.setDiffLevel(diffLevel);
        settlement.setCashierEmpId(cashierEmpId);
        // 不平（超一级容差，diffLevel>=2）生成差异审批；审批中心不可达时降级记录待人工
        if (diffLevel >= 2) {
            requestDiffApproval(storeId, bizDate, diff, diffLevel, settlement);
        }
        settlement.setStatus(diffLevel == 1 ? 1 : 0);
        // 幂等覆盖：同 store+counter+bizDate+cashier 已存在则复用同一条记录覆盖写
        DailySettlement saved = dailySettlementRepository.saveAndFlush(settlement);
        return toSettlementVO(saved);
    }

    /**
     * 按支付渠道汇总 FIN 实收；单渠道不可达/未命中即降级为 0 并跳过，不影响其他渠道。
     */
    private ChannelAggregate sumReceivedByChannel(Long storeId, LocalDate bizDate) {
        ChannelAggregate aggregate = new ChannelAggregate();
        for (int[] channel : RECEIPT_CHANNELS) {
            BigDecimal amount = sumOneChannelQuietly(storeId, bizDate, channel[0]);
            if (amount == null) {
                continue;
            }
            aggregate.total = aggregate.total.add(amount);
            switch (channel[1]) {
                case GROUP_CASH -> aggregate.cash = aggregate.cash.add(amount);
                case GROUP_WECHAT -> aggregate.wechat = aggregate.wechat.add(amount);
                case GROUP_ALIPAY -> aggregate.alipay = aggregate.alipay.add(amount);
                default -> aggregate.platform = aggregate.platform.add(amount);
            }
        }
        return aggregate;
    }

    private BigDecimal sumOneChannelQuietly(Long storeId, LocalDate bizDate, Integer channel) {
        try {
            ApiResult<BigDecimal> result = finSettlementClient.sumReceived(storeId, bizDate, channel);
            if (result != null && ApiResult.SUCCESS_CODE.equals(result.getCode())) {
                return nz(result.getData());
            }
            log.warn("FIN 实收查询未命中，渠道降级为0 storeId={} bizDate={} channel={} code={}",
                    storeId, bizDate, channel, result == null ? "null" : result.getCode());
        } catch (Exception e) {
            log.warn("FIN 实收查询不可达，渠道降级为0 storeId={} bizDate={} channel={}: {}",
                    storeId, bizDate, channel, e.getMessage());
        }
        return null;
    }

    /**
     * 差异超容差联动审批：employee 域暂无内部审批契约（ApprovalService 不可达），
     * 按降级策略记录待人工复核，不阻断日结落库。
     */
    private void requestDiffApproval(Long storeId, LocalDate bizDate, BigDecimal diff, int diffLevel,
                                     DailySettlement settlement) {
        log.warn("日结差异超容差需人工审批（审批中心不可达，记录待人工） storeId={} bizDate={} diff={} diffLevel={}",
                storeId, bizDate, diff, diffLevel);
        settlement.setApprovalId(null);
        if (settlement.getDiffReason() == null || settlement.getDiffReason().isBlank()) {
            settlement.setDiffReason("日结差异待人工复核");
        }
    }

    private static final class ChannelAggregate {
        private BigDecimal total = BigDecimal.ZERO;
        private BigDecimal cash = BigDecimal.ZERO;
        private BigDecimal wechat = BigDecimal.ZERO;
        private BigDecimal alipay = BigDecimal.ZERO;
        private BigDecimal platform = BigDecimal.ZERO;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleDiff(Long settlementId, String reason, Long approverEmpId) {
        if (reason == null || reason.isBlank()) {
            throw new BizException("STR_005", "差异原因必填");
        }
        DailySettlement settlement = dailySettlementRepository.findById(settlementId)
                .orElseThrow(() -> new BizException("COMMON_400", "日结单不存在"));
        settlement.setDiffReason(reason);
        settlement.setCheckerEmpId(approverEmpId);
        Integer diffLevel = settlement.getDiffLevel();
        if (diffLevel != null && diffLevel == 3) {
            settlement.setStatus(3);
        } else {
            settlement.setStatus(2);
        }
        dailySettlementRepository.save(settlement);
    }

    @Override
    public boolean offlineSettleAllowed(Long storeId) {
        // TODO 跨模块 PAY：离线时长≤2h 与本地券/价格有效期校验待接入
        Store store = entityManager.find(Store.class, storeId);
        if (store == null || !Integer.valueOf(1).equals(store.getStatus())) {
            throw new BizException("STR_006", "离线收银超时");
        }
        return true;
    }

    private void saveAppend(WeighingRecord record) {
        try {
            weighingRecordRepository.saveAndFlush(record);
        } catch (DataIntegrityViolationException e) {
            record.setWeighNo(nextWeighNo());
            try {
                weighingRecordRepository.saveAndFlush(record);
            } catch (DataIntegrityViolationException ex) {
                throw new BizException("COMMON_409", "称重流水号冲突");
            }
        }
    }

    private String nextWeighNo() {
        return "W" + LocalDateTime.now().format(NO_FORMAT)
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
    }

    private static int classifyDiff(BigDecimal diff) {
        BigDecimal abs = diff.abs();
        if (abs.compareTo(LEVEL_ONE_LIMIT) <= 0) {
            return 1;
        }
        if (abs.compareTo(LEVEL_TWO_LIMIT) <= 0) {
            return 2;
        }
        return 3;
    }

    @Override
    public Map<String, Object> checkout(Map<String, Object> body) {
        Long orderId = asLong(body.get("orderId"));
        if (orderId == null) {
            throw new BizException("STR_001", "订单ID不能为空");
        }
        OrderBriefVO brief = remoteOrderService.getOrderBrief(orderId).getData();
        if (brief == null) {
            throw new BizException("STR_002", "订单不存在");
        }
        if (brief.getStatus() != null && brief.getStatus() != 0) {
            throw new BizException("STR_003", "订单当前状态不可收银");
        }
        Long memberId = asLong(body.get("memberId"));
        BigDecimal orderAmount = nz(brief.getOrderAmount());
        BigDecimal discountRate = BigDecimal.ONE;
        if (memberId != null && memberId > 0) {
            MemberSnapshotVO member = remoteCrmService.snapshot(memberId).getData();
            if (member != null && member.getDiscountRate() != null) {
                discountRate = member.getDiscountRate();
            }
        }
        BigDecimal payable = orderAmount.multiply(discountRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal discount = orderAmount.subtract(payable).setScale(2, RoundingMode.HALF_UP);
        PayCreateCmd cmd = new PayCreateCmd();
        cmd.setOrderId(orderId);
        cmd.setPayChannel(asInt(body.getOrDefault("payChannel", 2)));
        cmd.setPayAmount(payable);
        cmd.setStoreId(asLong(body.get("storeId")));
        cmd.setCounterId(asLong(body.get("counterId")));
        cmd.setMemberId(memberId == null ? 0L : memberId);
        PaymentVO payment = remoteFinService.createPayment(cmd).getData();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orderId", orderId);
        result.put("orderAmount", orderAmount);
        result.put("discountRate", discountRate);
        result.put("discountAmount", discount);
        result.put("payableAmount", payable);
        result.put("payNo", payment == null ? null : payment.getPayNo());
        result.put("payStatus", payment == null ? null : payment.getPayStatus());
        return result;
    }

    @Override
    public Map<String, Object> checkoutCombined(Map<String, Object> body) {
        Object rawPayments = body.get("payments");
        if (!(rawPayments instanceof List<?> payments) || payments.isEmpty()) {
            return checkout(body);
        }
        Long orderId = asLong(body.get("orderId"));
        Long memberId = asLong(body.get("memberId"));
        Long storeId = asLong(body.get("storeId"));
        Long counterId = asLong(body.get("counterId"));
        List<Map<String, Object>> results = new ArrayList<>();
        for (Object item : payments) {
            if (!(item instanceof Map<?, ?> raw)) {
                continue;
            }
            Map<String, Object> pay = new LinkedHashMap<>();
            raw.forEach((k, v) -> pay.put(String.valueOf(k), v));
            PayCreateCmd cmd = new PayCreateCmd();
            cmd.setOrderId(orderId);
            cmd.setPayChannel(asInt(pay.get("payChannel")));
            cmd.setPayAmount(new BigDecimal(String.valueOf(pay.get("payAmount"))));
            cmd.setStoreId(storeId);
            cmd.setCounterId(counterId);
            cmd.setMemberId(memberId == null ? 0L : memberId);
            PaymentVO payment = remoteFinService.createPayment(cmd).getData();
            Map<String, Object> one = new LinkedHashMap<>();
            one.put("payChannel", cmd.getPayChannel());
            one.put("payAmount", cmd.getPayAmount());
            one.put("payNo", payment == null ? null : payment.getPayNo());
            one.put("payStatus", payment == null ? null : payment.getPayStatus());
            results.add(one);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orderId", orderId);
        result.put("payments", results);
        return result;
    }

    @Override
    public boolean handlePaymentCallback(Map<String, Object> body) {
        PayCallbackDTO dto = new PayCallbackDTO();
        dto.setChannel(str(body.get("channel")));
        dto.setPlatformTradeNo(str(body.get("platformTradeNo")));
        dto.setOutTradeNo(str(body.get("outTradeNo")));
        dto.setAmount(asDecimal(body.get("amount")));
        dto.setTradeStatus(str(body.get("tradeStatus")));
        dto.setSign(str(body.get("sign")));
        dto.setRawBody(str(body.get("rawBody")));
        Boolean success = remoteFinService.handleCallback(dto).getData();
        if (!Boolean.TRUE.equals(success)) {
            return false;
        }
        PaymentVO payment = remoteFinService.getPayment(dto.getOutTradeNo()).getData();
        if (payment != null && payment.getOrderId() != null) {
            remoteOrderService.notifyPaid(payment.getOrderId(), dto.getOutTradeNo(), dto.getAmount());
        }
        return true;
    }

    private static Long asLong(Object value) {
        return value == null ? null : value instanceof Number n ? n.longValue() : Long.parseLong(String.valueOf(value));
    }

    private static int asInt(Object value) {
        return value == null ? 0 : value instanceof Number n ? n.intValue() : Integer.parseInt(String.valueOf(value));
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static BigDecimal asDecimal(Object value) {
        return value == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(value));
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static WeighingVO toWeighingVO(WeighingRecord record) {
        WeighingVO vo = new WeighingVO();
        vo.setId(record.getId());
        vo.setWeighNo(record.getWeighNo());
        vo.setStoreId(record.getStore() == null ? null : record.getStore().getId());
        vo.setCounterId(record.getCounter() == null ? null : record.getCounter().getId());
        vo.setOrderId(record.getOrderId());
        vo.setOrderItemId(record.getOrderItemId());
        vo.setSkuId(record.getSkuId());
        vo.setBatchId(record.getBatchId());
        vo.setWeighSource(record.getWeighSource());
        vo.setGrossWeight(record.getGrossWeight());
        vo.setTareWeight(record.getTareWeight());
        vo.setNetWeight(record.getNetWeight());
        vo.setUnitPrice(record.getUnitPrice());
        vo.setCalcAmount(record.getCalcAmount());
        vo.setDiffAmount(record.getDiffAmount());
        vo.setDiffFlag(record.getDiffFlag());
        vo.setScaleNo(record.getScaleNo());
        vo.setOperatorEmpId(record.getOperatorEmpId());
        vo.setApprovalId(record.getApprovalId());
        vo.setCreateTime(record.getCreateTime());
        return vo;
    }

    private static DailySettlementVO toSettlementVO(DailySettlement settlement) {
        DailySettlementVO vo = new DailySettlementVO();
        vo.setId(settlement.getId());
        vo.setStoreId(settlement.getStore() == null ? null : settlement.getStore().getId());
        vo.setCounterId(settlement.getCounterId());
        vo.setBizDate(settlement.getBizDate());
        vo.setOrderCount(settlement.getOrderCount());
        vo.setReceivableAmount(settlement.getReceivableAmount());
        vo.setReceivedAmount(settlement.getReceivedAmount());
        vo.setCashAmount(settlement.getCashAmount());
        vo.setWechatAmount(settlement.getWechatAmount());
        vo.setAlipayAmount(settlement.getAlipayAmount());
        vo.setPlatformAmount(settlement.getPlatformAmount());
        vo.setRefundAmount(settlement.getRefundAmount());
        vo.setDiffAmount(settlement.getDiffAmount());
        vo.setDiffLevel(settlement.getDiffLevel());
        vo.setDiffReason(settlement.getDiffReason());
        vo.setCashierEmpId(settlement.getCashierEmpId());
        vo.setCheckerEmpId(settlement.getCheckerEmpId());
        vo.setApprovalId(settlement.getApprovalId());
        vo.setSignUrl(settlement.getSignUrl());
        vo.setStatus(settlement.getStatus());
        vo.setCreateTime(settlement.getCreateTime());
        vo.setUpdateTime(settlement.getUpdateTime());
        return vo;
    }
}