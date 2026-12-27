package com.fci.crm.service.impl;

import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.crm.service.GroupBuyService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 团购规则实现：按目标件数成团，团长按成交金额 10% 生成佣金。
 */
@Service
@RequiredArgsConstructor
public class GroupBuyServiceImpl implements GroupBuyService {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public List<Map<String, Object>> list(Long storeId, Integer status) {
        StringBuilder sql = new StringBuilder("SELECT * FROM crm_group_buy WHERE 1=1");
        List<Object> args = new ArrayList<>();
        if (storeId != null) {
            sql.append(" AND store_id=?");
            args.add(storeId);
        }
        if (status != null) {
            sql.append(" AND status=?");
            args.add(status);
        }
        sql.append(" ORDER BY id DESC LIMIT 200");
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(Map<String, Object> body) {
        String groupNo = "GB" + System.currentTimeMillis();
        jdbcTemplate.update("INSERT INTO crm_group_buy(group_no,sku_id,store_id,leader_member_id,target_qty,joined_qty,"
                        + "group_price,status,expire_time,create_time,update_time) VALUES(?,?,?,?,?,0,?,0,?,?,?)",
                groupNo, asLong(body.get("skuId")), asLong(body.get("storeId")), asLong(body.get("leaderMemberId")),
                asInt(body.get("targetQty")), asDecimal(body.get("groupPrice")), str(body.get("expireTime")),
                LocalDateTime.now(), LocalDateTime.now());
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> join(Long groupId, Map<String, Object> body) {
        Map<String, Object> group = jdbcTemplate.queryForMap("SELECT * FROM crm_group_buy WHERE id=?", groupId);
        if (asInt(group.get("status")) != 0) {
            throw new BizException(ErrorCode.COMMON_409, "团购已结束");
        }
        Long memberId = asLong(body.get("memberId"));
        int qty = Math.max(asInt(body.get("qty")), 1);
        List<Map<String, Object>> exists = jdbcTemplate.queryForList(
                "SELECT * FROM crm_group_member WHERE group_id=? AND member_id=?", groupId, memberId);
        if (exists.isEmpty()) {
            jdbcTemplate.update("INSERT INTO crm_group_member(group_id,member_id,qty,pay_amount,join_time) "
                            + "VALUES(?,?,?,?,?)", groupId, memberId, qty, asDecimal(body.get("payAmount")),
                    LocalDateTime.now());
        } else {
            jdbcTemplate.update("UPDATE crm_group_member SET qty=qty+?,pay_amount=pay_amount+? "
                            + "WHERE group_id=? AND member_id=?", qty, asDecimal(body.get("payAmount")), groupId, memberId);
        }
        jdbcTemplate.update("UPDATE crm_group_buy SET joined_qty=joined_qty+?,update_time=? WHERE id=?",
                qty, LocalDateTime.now(), groupId);
        int joined = asInt(jdbcTemplate.queryForObject(
                "SELECT joined_qty FROM crm_group_buy WHERE id=?", Integer.class, groupId));
        int target = asInt(jdbcTemplate.queryForObject(
                "SELECT target_qty FROM crm_group_buy WHERE id=?", Integer.class, groupId));
        boolean success = joined >= target;
        if (success) {
            jdbcTemplate.update("UPDATE crm_group_buy SET status=1,update_time=? WHERE id=?",
                    LocalDateTime.now(), groupId);
            generateCommission(groupId);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("groupId", groupId);
        result.put("joinedQty", joined);
        result.put("targetQty", target);
        result.put("success", success);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> complete(Long groupId) {
        jdbcTemplate.update("UPDATE crm_group_buy SET status=1,update_time=? WHERE id=? AND status=0",
                LocalDateTime.now(), groupId);
        int rows = generateCommission(groupId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("groupId", groupId);
        result.put("commissionRows", rows);
        return result;
    }

    @Override
    public List<Map<String, Object>> commissions(Long groupId) {
        return jdbcTemplate.queryForList(
                "SELECT * FROM crm_commission WHERE group_id=? ORDER BY id", groupId);
    }

    private int generateCommission(Long groupId) {
        Map<String, Object> group = jdbcTemplate.queryForMap("SELECT * FROM crm_group_buy WHERE id=?", groupId);
        Long leaderId = asLong(group.get("leader_member_id"));
        if (leaderId == null) {
            return 0;
        }
        BigDecimal total = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(pay_amount),0) FROM crm_group_member WHERE group_id=?",
                BigDecimal.class, groupId);
        BigDecimal commission = (total == null ? BigDecimal.ZERO : total)
                .multiply(new BigDecimal("0.10")).setScale(2, RoundingMode.HALF_UP);
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM crm_commission WHERE group_id=? AND member_id=?",
                Integer.class, groupId, leaderId);
        if (exists != null && exists > 0) {
            return 0;
        }
        jdbcTemplate.update("INSERT INTO crm_commission(group_id,member_id,commission_amount,status,create_time) "
                + "VALUES(?,?,?,0,?)", groupId, leaderId, commission, LocalDateTime.now());
        return 1;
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
}
