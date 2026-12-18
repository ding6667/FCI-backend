package com.fci.stk.mq;

import com.fci.common.trade.TradeEvent;
import com.fci.stk.entity.TTradeEventConsume;
import com.fci.stk.repository.TradeEventConsumeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * 交易事件消费幂等（C-MQ-TRADE@1）：以 (event_id, consumer) 唯一键抢占记录。
 * 状态读写用独立事务提交，使重试次数在业务事务回滚后仍能保留并驱动死信判定。
 */
@Service
@RequiredArgsConstructor
public class TradeEventConsumeService {

    private static final byte STATUS_PROCESSING = 0;

    private static final byte STATUS_SUCCESS = 1;

    private static final byte STATUS_FAILED = 2;

    private final TradeEventConsumeRepository consumeRepository;

    /**
     * 抢占幂等键。返回 null 表示该事件此前已成功消费，调用方应直接确认并跳过；
     * 否则返回待处理的消费记录（重试场景下携带已累计的重试次数）。
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public TTradeEventConsume beginConsume(TradeEvent event, String consumer, String eventType) {
        Optional<TTradeEventConsume> existing =
                consumeRepository.findByEventIdAndConsumer(event.getEventId(), consumer);
        if (existing.isPresent()) {
            return existing.get().getConsumeStatus() == STATUS_SUCCESS ? null : existing.get();
        }
        TTradeEventConsume record = new TTradeEventConsume();
        record.setEventId(event.getEventId());
        record.setConsumer(consumer);
        record.setEventType(eventType);
        record.setOrderNo(event.getOrderNo());
        record.setConsumeStatus(STATUS_PROCESSING);
        record.setRetryCount(0);
        return consumeRepository.saveAndFlush(record);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markSuccess(TTradeEventConsume record) {
        record.setConsumeStatus(STATUS_SUCCESS);
        record.setConsumeTime(LocalDateTime.now());
        record.setErrorMsg(null);
        consumeRepository.save(record);
    }

    /**
     * 记录一次失败并返回累计重试次数，供调用方判断重新入队还是转死信。
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int markFailure(TTradeEventConsume record, String error) {
        int retries = (record.getRetryCount() == null ? 0 : record.getRetryCount()) + 1;
        record.setConsumeStatus(STATUS_FAILED);
        record.setRetryCount(retries);
        record.setErrorMsg(error != null && error.length() > 500 ? error.substring(0, 500) : error);
        consumeRepository.save(record);
        return retries;
    }
}