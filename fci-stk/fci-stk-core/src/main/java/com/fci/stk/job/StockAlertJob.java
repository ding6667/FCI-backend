package com.fci.stk.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 库存预警定时任务（STK-D03）：每小时刷新近效期标记与安全库存预警。
 */
@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class StockAlertJob {

    private final JdbcTemplate jdbcTemplate;

    @Scheduled(fixedDelay = 3_600_000L, initialDelay = 60_000L)
    public void refreshWarnings() {
        try {
            int nearExpiry = jdbcTemplate.update(
                    "UPDATE stk_batch SET near_expiry_flag=1,update_time=NOW() "
                            + "WHERE remaining_days<=3 AND status=0 AND is_deleted=0 AND near_expiry_flag=0");
            int warn = jdbcTemplate.update(
                    "UPDATE stk_inventory SET warn_flag=1,update_time=NOW() "
                            + "WHERE available_qty<safety_qty AND is_deleted=0 AND warn_flag=0");
            int normal = jdbcTemplate.update(
                    "UPDATE stk_inventory SET warn_flag=0,update_time=NOW() "
                            + "WHERE available_qty>=safety_qty AND is_deleted=0 AND warn_flag=1");
            if (nearExpiry + warn + normal > 0) {
                log.info("库存预警刷新完成：nearExpiry={}, warn={}, normal={}", nearExpiry, warn, normal);
            }
        } catch (Exception e) {
            log.warn("库存预警刷新失败：{}", e.getMessage());
        }
    }
}