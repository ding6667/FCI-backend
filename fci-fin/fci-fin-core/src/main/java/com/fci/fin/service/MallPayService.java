package com.fci.fin.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fci.common.api.ApiResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.fin.constant.FinConstants;
import com.fci.fin.constant.FinErrors;
import com.fci.fin.dto.InvoiceDtos.InvoiceApplyCmd;
import com.fci.fin.dto.InvoiceDtos.InvoiceVO;
import com.fci.fin.dto.PaymentDtos.PayCallbackCmd;
import com.fci.fin.dto.PaymentDtos.PaymentVO;
import com.fci.fin.dto.mall.MallPayDtos.InvoiceApplyVO;
import com.fci.fin.dto.mall.MallPayDtos.InvoiceEligibleVO;
import com.fci.fin.dto.mall.MallPayDtos.MallInvoiceApplyCmd;
import com.fci.fin.dto.mall.MallPayDtos.MockPayVO;
import com.fci.fin.dto.mall.MallPayDtos.PayStatusVO;
import com.fci.fin.entity.Invoice;
import com.fci.fin.mapper.InvoiceMapper;
import com.fci.oms.api.OrderPayInfoVO;
import com.fci.oms.api.RemoteOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 顾客端支付与发票（P1–P4）：演示支付（复用回调主链）、可开票订单、开票申请。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MallPayService {

	private final PaymentService paymentService;

	private final InvoiceService invoiceService;

	private final InvoiceMapper invoiceMapper;

	private final RemoteOrderService remoteOrderService;

	@Value("${fci.fin.mall.mock-pay:true}")
	private boolean mockPayEnabled;

	/* ---------------- P1 演示支付 ---------------- */

	public MockPayVO mockSuccess(long memberId, String payNo) {
		if (!mockPayEnabled) {
			throw new BizException("PAY_008", "演示支付未开启");
		}
		PaymentVO payment = requirePayment(payNo);
		if (payment.getMemberId() == null || payment.getMemberId() != memberId) {
			throw new BizException("PAY_009", "支付单不属于当前会员");
		}
		if (payment.getPayStatus() == null || payment.getPayStatus() != FinConstants.PAY_SUCCESS) {
			PayCallbackCmd cb = new PayCallbackCmd();
			cb.setChannel(payChannelCode(payment.getPayChannel()));
			cb.setPlatformTradeNo("MOCK-" + payment.getPayNo());
			cb.setOutTradeNo(payment.getPayNo());
			cb.setAmount(payment.getPayAmount());
			cb.setTradeStatus("SUCCESS");
			cb.setPaidTime(LocalDateTime.now());
			cb.setFeeAmount(BigDecimal.ZERO);
			cb.setSign("MOCK");
			cb.setRawBody("{\"mock\":true,\"payNo\":\"" + payment.getPayNo() + "\"}");
			paymentService.handleCallback(cb);
		}
		PaymentVO latest = requirePayment(payNo);
		MockPayVO vo = new MockPayVO();
		vo.setPayNo(latest.getPayNo());
		vo.setPayStatus(latest.getPayStatus());
		vo.setPayStatusText(payStatusText(latest.getPayStatus()));
		OrderPayInfoVO order = orderPayInfo(latest.getOrderId());
		if (order != null) {
			vo.setOrderNo(order.getOrderNo());
			vo.setOrderStatus(order.getStatus());
			vo.setOrderStatusText(orderStatusText(order.getStatus()));
		}
		return vo;
	}

	/* ---------------- P2 支付单查询 ---------------- */

	public PayStatusVO payStatus(long memberId, String payNo) {
		PaymentVO payment = requirePayment(payNo);
		if (payment.getMemberId() == null || payment.getMemberId() != memberId) {
			throw new BizException("PAY_009", "支付单不属于当前会员");
		}
		PayStatusVO vo = new PayStatusVO();
		vo.setPayNo(payment.getPayNo());
		vo.setOrderId(payment.getOrderId());
		vo.setPayStatus(payment.getPayStatus());
		vo.setPayStatusText(payStatusText(payment.getPayStatus()));
		vo.setPayAmount(payment.getPayAmount());
		vo.setPayChannel(payment.getPayChannel());
		vo.setPayChannelText(payChannelText(payment.getPayChannel()));
		return vo;
	}

	/* ---------------- P3 可开票订单 ---------------- */

	public List<InvoiceEligibleVO> eligibleOrders(long memberId) {
		List<Map<String, Object>> finished;
		try {
			ApiResult<List<Map<String, Object>>> result = remoteOrderService.finishedOrders(memberId);
			if (result == null || !ApiResult.SUCCESS_CODE.equals(result.getCode()) || result.getData() == null) {
				return List.of();
			}
			finished = result.getData();
		}
		catch (RuntimeException e) {
			log.warn("查询已完成订单失败 memberId={}", memberId, e);
			return List.of();
		}
		if (finished.isEmpty()) {
			return List.of();
		}
		Set<Long> invoicedOrderIds = loadInvoicedOrderIds(memberId);
		List<InvoiceEligibleVO> result = new ArrayList<>();
		for (Map<String, Object> o : finished) {
			Long orderId = asLong(o.get("orderId"));
			if (orderId == null || invoicedOrderIds.contains(orderId)) {
				continue;
			}
			InvoiceEligibleVO vo = new InvoiceEligibleVO();
			vo.setOrderNo(o.get("orderNo") == null ? null : String.valueOf(o.get("orderNo")));
			vo.setStoreName(o.get("storeName") == null ? null : String.valueOf(o.get("storeName")));
			vo.setPaidAmount(o.get("paidAmount") == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(o.get("paidAmount"))));
			vo.setPaidTimeText(o.get("paidTimeText") == null ? null : String.valueOf(o.get("paidTimeText")));
			result.add(vo);
			if (result.size() >= 5) {
				break;
			}
		}
		return result;
	}

	/* ---------------- P4 开票申请 ---------------- */

	public InvoiceApplyVO applyInvoice(long memberId, MallInvoiceApplyCmd cmd) {
		if (cmd == null || !StringUtils.hasText(cmd.getOrderNo())) {
			throw new BizException(ErrorCode.COMMON_400, "订单号不能为空");
		}
		Map<String, Object> order;
		try {
			ApiResult<Map<String, Object>> result = remoteOrderService.orderByNo(cmd.getOrderNo().trim());
			order = result == null || !ApiResult.SUCCESS_CODE.equals(result.getCode()) ? null : result.getData();
		}
		catch (RuntimeException e) {
			log.warn("查询订单失败 orderNo={}", cmd.getOrderNo(), e);
			order = null;
		}
		if (order == null) {
			throw new BizException(ErrorCode.COMMON_404, "订单不存在");
		}
		Long orderMemberId = asLong(order.get("memberId"));
		if (orderMemberId == null || orderMemberId != memberId) {
			throw new BizException(ErrorCode.COMMON_404, "订单不存在");
		}
		Integer orderStatus = order.get("status") == null ? null : ((Number) order.get("status")).intValue();
		if (orderStatus == null || orderStatus != 6) {
			throw new BizException(ErrorCode.COMMON_400, "仅已完成订单可开票");
		}
		Long orderId = asLong(order.get("orderId"));
		// 已存在申请中/已开具的发票 → 幂等返回
		Invoice existing = invoiceMapper.selectOne(Wrappers.<Invoice>lambdaQuery()
			.eq(Invoice::getOrderId, orderId)
			.eq(Invoice::getMemberId, memberId)
			.in(Invoice::getIssueStatus, FinConstants.INVOICE_APPLYING, FinConstants.INVOICE_ISSUED)
			.orderByDesc(Invoice::getId)
			.last("LIMIT 1"));
		if (existing != null) {
			return toApplyVO(existing);
		}
		String title = cmd.getTitle() == null ? "" : cmd.getTitle().trim();
		if (title.isEmpty() || title.length() > 100) {
			throw new BizException(ErrorCode.COMMON_400, "请填写发票抬头");
		}
		String titleTypeStr = cmd.getTitleType() == null ? "PERSONAL" : cmd.getTitleType().trim().toUpperCase();
		int titleType = "COMPANY".equals(titleTypeStr) || "2".equals(titleTypeStr) ? FinConstants.TITLE_COMPANY
				: FinConstants.TITLE_PERSONAL;
		String taxNo = cmd.getTaxNo() == null ? null : cmd.getTaxNo().trim().toUpperCase();
		if (titleType == FinConstants.TITLE_COMPANY && (taxNo == null || !taxNo.matches("^[0-9A-Z]{15,20}$"))) {
			throw new BizException(ErrorCode.COMMON_400, "请填写正确的企业税号");
		}
		if (titleType == FinConstants.TITLE_PERSONAL) {
			taxNo = null;
		}
		String email = cmd.getEmail() == null ? null : cmd.getEmail().trim();
		if (StringUtils.hasText(email) && !email.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) {
			throw new BizException(ErrorCode.COMMON_400, "请填写正确的邮箱");
		}
		BigDecimal amount = order.get("receivableAmount") == null ? BigDecimal.ZERO
				: new BigDecimal(String.valueOf(order.get("receivableAmount")));
		if (amount.signum() <= 0) {
			throw new BizException(ErrorCode.COMMON_400, "订单金额异常，无法开票");
		}
		InvoiceApplyCmd applyCmd = new InvoiceApplyCmd();
		applyCmd.setOrderId(orderId);
		applyCmd.setMemberId(memberId);
		applyCmd.setTitleType(titleType);
		applyCmd.setBuyerName(title);
		applyCmd.setBuyerTaxNo(taxNo);
		applyCmd.setBuyerPhone(order.get("receiverPhone") == null ? null : String.valueOf(order.get("receiverPhone")));
		applyCmd.setBuyerEmail(email);
		applyCmd.setInvoiceType(FinConstants.INVOICE_TYPE_E_NORMAL);
		applyCmd.setAmountWithTax(amount);
		applyCmd.setTaxRate(BigDecimal.ZERO);
		applyCmd.setRemark("小程序开票");
		InvoiceVO created = invoiceService.apply(applyCmd);
		InvoiceApplyVO vo = new InvoiceApplyVO();
		vo.setId(created.getId());
		vo.setInvoiceNo(created.getInvoiceNo());
		vo.setStatus(created.getIssueStatus());
		vo.setStatusText(invoiceStatusText(created.getIssueStatus()));
		return vo;
	}

	/* ---------------- 辅助 ---------------- */

	private PaymentVO requirePayment(String payNo) {
		if (!StringUtils.hasText(payNo)) {
			throw new BizException(FinErrors.PAY_006, "支付单不存在");
		}
		PaymentVO payment;
		try {
			payment = paymentService.getByPayNo(payNo.trim());
		}
		catch (BizException e) {
			throw new BizException(FinErrors.PAY_006, "支付单不存在");
		}
		if (payment == null) {
			throw new BizException(FinErrors.PAY_006, "支付单不存在");
		}
		return payment;
	}

	private OrderPayInfoVO orderPayInfo(Long orderId) {
		if (orderId == null) {
			return null;
		}
		try {
			ApiResult<OrderPayInfoVO> result = remoteOrderService.payInfo(orderId);
			if (result != null && ApiResult.SUCCESS_CODE.equals(result.getCode())) {
				return result.getData();
			}
		}
		catch (RuntimeException e) {
			log.debug("查询订单支付信息失败 orderId={}：{}", orderId, e.getMessage());
		}
		return null;
	}

	private Set<Long> loadInvoicedOrderIds(long memberId) {
		return invoiceMapper.selectList(Wrappers.<Invoice>lambdaQuery()
				.eq(Invoice::getMemberId, memberId)
				.in(Invoice::getIssueStatus, FinConstants.INVOICE_APPLYING, FinConstants.INVOICE_ISSUED)
				.select(Invoice::getOrderId))
			.stream()
			.map(Invoice::getOrderId)
			.filter(Objects::nonNull)
			.collect(Collectors.toSet());
	}

	private InvoiceApplyVO toApplyVO(Invoice invoice) {
		InvoiceApplyVO vo = new InvoiceApplyVO();
		vo.setId(invoice.getId());
		vo.setInvoiceNo(invoice.getInvoiceNo());
		vo.setStatus(invoice.getIssueStatus());
		vo.setStatusText(invoiceStatusText(invoice.getIssueStatus()));
		return vo;
	}

	private static Long asLong(Object value) {
		if (value == null) {
			return null;
		}
		if (value instanceof Number n) {
			return n.longValue();
		}
		try {
			return Long.valueOf(String.valueOf(value));
		}
		catch (NumberFormatException e) {
			return null;
		}
	}

	private static String payChannelCode(Integer payChannel) {
		if (payChannel != null && payChannel == FinConstants.CHANNEL_ALIPAY) {
			return "ALIPAY";
		}
		return "WECHAT";
	}

	private static String payChannelText(Integer payChannel) {
		if (payChannel == null) {
			return "未知";
		}
		return switch (payChannel) {
			case FinConstants.CHANNEL_CASH -> "现金";
			case FinConstants.CHANNEL_WECHAT -> "微信支付";
			case FinConstants.CHANNEL_ALIPAY -> "支付宝";
			case FinConstants.CHANNEL_UNIONPAY -> "银联";
			case FinConstants.CHANNEL_PLATFORM -> "平台代收";
			case FinConstants.CHANNEL_BALANCE -> "会员余额";
			case FinConstants.CHANNEL_OFFLINE_POS -> "离线POS挂账";
			default -> "未知";
		};
	}

	private static String payStatusText(Integer status) {
		if (status == null) {
			return "";
		}
		return switch (status) {
			case FinConstants.PAY_WAIT -> "待支付";
			case FinConstants.PAY_PAYING -> "支付中";
			case FinConstants.PAY_SUCCESS -> "已支付";
			case FinConstants.PAY_FAILED -> "支付失败";
			case FinConstants.PAY_PARTIAL_REFUND -> "部分退款";
			case FinConstants.PAY_FULL_REFUND -> "全额退款";
			default -> "";
		};
	}

	private static String invoiceStatusText(Integer status) {
		if (status == null) {
			return "";
		}
		return switch (status) {
			case FinConstants.INVOICE_APPLYING -> "待开具";
			case FinConstants.INVOICE_ISSUED -> "已开具";
			case FinConstants.INVOICE_FAILED -> "开具失败";
			case FinConstants.INVOICE_RED -> "已红冲";
			case FinConstants.INVOICE_VOID -> "已作废";
			default -> "";
		};
	}

	private static String orderStatusText(Integer status) {
		if (status == null) {
			return "";
		}
		return switch (status) {
			case 0 -> "待付款";
			case 1, 2 -> "待拣货";
			case 3 -> "拣货中";
			case 4 -> "配送中";
			case 5 -> "待自提";
			case 6 -> "已完成";
			case 7 -> "已取消";
			case 8 -> "售后中";
			default -> "";
		};
	}
}