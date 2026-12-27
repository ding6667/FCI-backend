package com.fci.omp.service.impl;

import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.omp.service.PlatformOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 平台订单实现：mock 拉单落库，接单/回传/重试状态均持久化并幂等。
 */
@Service
@RequiredArgsConstructor
public class PlatformOrderServiceImpl implements PlatformOrderService {

    private final JdbcTemplate jdbcTemplate;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> pull(Long platformId) {
        Random random = new Random();
        String orderNo = "PLAT" + System.currentTimeMillis();
        Map<String, Object> existing = null;
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT * FROM omp_platform_order WHERE platform_order_no=?", orderNo);
        if (!rows.isEmpty()) {
            existing = rows.get(0);
        } else {
            jdbcTemplate.update("INSERT INTO omp_platform_order(platform_id,platform_order_no,sku_id,qty,amount,"
                            + "status,retry_count,payload_json,create_time,update_time) VALUES(?,?,?,?,?,0,0,?,?,?)",
                    platformId == null ? 1L : platformId, orderNo, 1 + random.nextInt(10), 1 + random.nextInt(3),
                    BigDecimal.valueOf(10 + random.nextInt(90)).setScale(2), "{\"mock\":true}",
                    LocalDateTime.now(), LocalDateTime.now());
            existing = jdbcTemplate.queryForMap(
                    "SELECT * FROM omp_platform_order WHERE platform_order_no=?", orderNo);
        }
        Map<String, Object> result = new LinkedHashMap<>(existing);
        result.put("mock", true);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean accept(String platformOrderNo) {
        int n = jdbcTemplate.update("UPDATE omp_platform_order SET status=1,update_time=? "
                        + "WHERE platform_order_no=? AND status=0",
                LocalDateTime.now(), platformOrderNo);
        if (n == 0) {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM omp_platform_order WHERE platform_order_no=?", Integer.class, platformOrderNo);
            if (count == null || count == 0) {
                throw new BizException(ErrorCode.COMMON_404, "平台订单不存在");
            }
            return true;
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean callback(String platformOrderNo, Integer status) {
        return jdbcTemplate.update("UPDATE omp_platform_order SET status=?,update_time=? WHERE platform_order_no=?",
                status == null ? 1 : status, LocalDateTime.now(), platformOrderNo) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int retryFailed() {
        return jdbcTemplate.update("UPDATE omp_platform_order SET status=0,retry_count=retry_count+1,"
                + "update_time=? WHERE status=3 AND retry_count<3", LocalDateTime.now());
    }

    @Override
    public List<Map<String, Object>> list(Integer status) {
        if (status == null) {
            return jdbcTemplate.queryForList("SELECT * FROM omp_platform_order ORDER BY id DESC LIMIT 200");
        }
        return jdbcTemplate.queryForList(
                "SELECT * FROM omp_platform_order WHERE status=? ORDER BY id DESC LIMIT 200", status);
    }
}
