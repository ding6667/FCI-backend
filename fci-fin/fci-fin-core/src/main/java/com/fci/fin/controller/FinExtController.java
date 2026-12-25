package com.fci.fin.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 财务域扩展接口：报表导出（FIN-D01）、电子发票 mock（FIN-D02）、
 * 支付渠道 mock 预下单（FIN-D03）、成本审批校验（FIN-D04）。
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "财务-报表/发票/支付扩展")
public class FinExtController {

    private final JdbcTemplate jdbcTemplate;

    @GetMapping(value = "/reports/export", produces = "text/csv;charset=UTF-8")
    @PreAuthorize("hasAuthority('fin:bi:view')")
    @Operation(summary = "经营报表导出 CSV（按日期范围）")
    public ResponseEntity<byte[]> exportReport(@RequestParam(required = false) String from,
                                                @RequestParam(required = false) String to,
                                                @RequestParam(required = false) Long storeId) {
        String f = from == null || from.isBlank() ? LocalDate.now().minusDays(30).toString() : from;
        String t = to == null || to.isBlank() ? LocalDate.now().toString() : to;
        String sql = "SELECT biz_date,store_id,channel,sale_amount,gross_profit,gross_margin,order_count,waste_amount "
                + "FROM fin_rpt_daily_sales WHERE biz_date BETWEEN ? AND ?"
                + (storeId == null ? "" : " AND store_id=" + storeId) + " ORDER BY biz_date,store_id";
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, f, t);
        StringBuilder csv = new StringBuilder();
        csv.append("\uFEFF日期,门店ID,渠道,销售额,毛利,毛利率,订单数,损耗金额\n");
        for (Map<String, Object> row : rows) {
            csv.append(row.get("biz_date")).append(',')
                    .append(row.get("store_id")).append(',')
                    .append(nullSafe(row.get("channel"))).append(',')
                    .append(nullSafe(row.get("sale_amount"))).append(',')
                    .append(nullSafe(row.get("gross_profit"))).append(',')
                    .append(nullSafe(row.get("gross_margin"))).append(',')
                    .append(nullSafe(row.get("order_count"))).append(',')
                    .append(nullSafe(row.get("waste_amount"))).append('\n');
        }
        String filename = "report_" + f + "_" + t + ".csv";
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=" + filename)
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    @PostMapping("/invoices/{id}:mock-issue")
    @PreAuthorize("hasAuthority('fin:invoice:manage')")
    @Operation(summary = "电子发票 mock 开具（返回随机发票号，不接税务平台）")
    public ApiResult<Map<String, Object>> mockIssueInvoice(@PathVariable Long id) {
        String invoiceNo = "MOCK-INV-" + System.currentTimeMillis();
        int n = jdbcTemplate.update("UPDATE fin_invoice SET issue_status=1,invoice_no=?,update_time=? WHERE id=?",
                invoiceNo, LocalDateTime.now(), id);
        if (n == 0) {
            throw new BizException(ErrorCode.COMMON_404, "发票记录不存在");
        }
        return ApiResult.ok(Map.of("id", id, "invoiceNo", invoiceNo, "issueStatus", 1, "mock", true));
    }

    @PostMapping("/payments:mock-prepay")
    @PreAuthorize("hasAuthority('fin:payment:manage')")
    @Operation(summary = "支付渠道 mock 预下单（返回随机调起参数）")
    public ApiResult<Map<String, Object>> mockPrepay(@RequestBody Map<String, Object> body) {
        String payNo = "MOCKPAY" + System.currentTimeMillis();
        return ApiResult.ok(Map.of(
                "payNo", payNo,
                "channel", body.get("channel") == null ? "WECHAT" : String.valueOf(body.get("channel")),
                "prepayId", "mock_prepay_" + Math.abs(payNo.hashCode()),
                "nonceStr", "mock_nonce_" + System.nanoTime(),
                "sign", "MOCK-SIGN",
                "expireSeconds", 7200,
                "mock", true));
    }

    @GetMapping("/sku-costs:approval-check")
    @PreAuthorize("hasAuthority('fin:cost:view')")
    @Operation(summary = "成本涨幅审批校验（返回是否需审批与 mock 审批建议）")
    public ApiResult<Map<String, Object>> costApprovalCheck(@RequestParam Long skuId,
                                                             @RequestParam BigDecimal newCost,
                                                             @RequestParam(required = false) Long storeId) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT cost_price FROM fin_sku_cost WHERE sku_id=? AND store_id=? ORDER BY effective_date DESC,id DESC LIMIT 1",
                skuId, storeId == null ? 0L : storeId);
        BigDecimal prev = rows.isEmpty() ? null : new BigDecimal(String.valueOf(rows.get(0).get("cost_price")));
        boolean needApproval = prev != null && prev.signum() > 0
                && newCost.subtract(prev).abs().compareTo(prev.multiply(new BigDecimal("0.20"))) > 0;
        return ApiResult.ok(Map.of("skuId", skuId, "prevCost", prev == null ? BigDecimal.ZERO : prev,
                "newCost", newCost, "needApproval", needApproval,
                "approvalNo", needApproval ? "AP-MOCK-" + System.currentTimeMillis() : "", "mock", true));
    }

    private static Object nullSafe(Object o) {
        return o == null ? "" : o;
    }
}