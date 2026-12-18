package com.fci.omp.service;

import com.fci.common.exception.BizException;
import com.fci.common.trade.TradeEvent;
import com.fci.common.trade.TradeEventLine;

import com.fci.omp.entity.TradeEventConsume;
import com.fci.omp.repository.TradeEventConsumeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * {@code order.paid} 消费编排：以幂等表抢占去重，再对订单涉及 sku/store 刷新渠道可售。
 */
@Service
@RequiredArgsConstructor
public class OrderPaidConsumeService {

    public static final String CONSUMER = "omp.order-paid";
    private static final String EVENT_TYPE_ORDER_PAID = "ORDER_PAID";
    /** 最多重试 3 次，超出后拒绝重入队进死信。 */
    public static final int MAX_RETRY = 3;

    private static final int STATUS_PROCESSING = 0;
    private static final int STATUS_SUCCESS = 1;
    private static final int STATUS_FAILURE = 2;
    private static final int ERROR_MSG_MAX_LEN = 500;

    private final TradeEventConsumeRepository consumeRepository;
    private final ChannelSyncService channelSyncService;

    /**
     * 抢占幂等键。已成功消费直接返回已处理；失败重试时递增重试次数。
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public Attempt beginAttempt(TradeEvent event) {
        return consumeRepository.findByEventIdAndConsumer(event.getEventId(), CONSUMER)
                .map(row -> {
                    if (Integer.valueOf(STATUS_SUCCESS).equals(row.getConsumeStatus())) {
                        return new Attempt(true, retryOf(row));
                    }
                    row.setRetryCount(retryOf(row) + 1);
                    row.setConsumeStatus(STATUS_PROCESSING);
                    row.setErrorMsg(null);
                    consumeRepository.save(row);
                    return new Attempt(false, row.getRetryCount());
                })
                .orElseGet(() -> {
                    TradeEventConsume row = new TradeEventConsume();
                    row.setEventId(event.getEventId());
                    row.setConsumer(CONSUMER);
                    row.setEventType(EVENT_TYPE_ORDER_PAID);
                    row.setOrderNo(event.getOrderNo());
                    row.setConsumeStatus(STATUS_PROCESSING);
                    row.setRetryCount(0);
                    consumeRepository.save(row);
                    return new Attempt(false, 0);
                });
    }

    /**
     * 执行副作用：订单每一行按 store 刷新可售量，同一事务内失败整体回滚。
     */
    @Transactional(rollbackFor = Exception.class)
    public void execute(TradeEvent event) {
        List<TradeEventLine> lines = event.getLines();
        if (event.getStoreId() == null || lines == null || lines.isEmpty()) {
            throw new BizException("OMP_003", "交易事件缺少门店或商品明细");
        }
        for (TradeEventLine line : lines) {
            if (line == null || line.getSkuId() == null) {
                continue;
            }
            channelSyncService.publishSellable(line.getSkuId(), event.getStoreId());
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void markSuccess(String eventId) {
        consumeRepository.findByEventIdAndConsumer(eventId, CONSUMER).ifPresent(row -> {
            row.setConsumeStatus(STATUS_SUCCESS);
            row.setConsumeTime(LocalDateTime.now());
            row.setErrorMsg(null);
            consumeRepository.save(row);
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void markFailure(String eventId, String errorMsg) {
        consumeRepository.findByEventIdAndConsumer(eventId, CONSUMER).ifPresent(row -> {
            row.setConsumeStatus(STATUS_FAILURE);
            row.setErrorMsg(truncate(errorMsg));
            consumeRepository.save(row);
        });
    }

    private int retryOf(TradeEventConsume row) {
        return row.getRetryCount() == null ? 0 : row.getRetryCount();
    }

    private String truncate(String msg) {
        if (msg == null) {
            return null;
        }
        return msg.length() <= ERROR_MSG_MAX_LEN ? msg : msg.substring(0, ERROR_MSG_MAX_LEN);
    }

    /** 一次消费尝试的结果：{@code attempt} 为第几次处理（0 表示首次），供上层判定是否再入队。 */
    public record Attempt(boolean alreadyConsumed, int attempt) {
    }
}