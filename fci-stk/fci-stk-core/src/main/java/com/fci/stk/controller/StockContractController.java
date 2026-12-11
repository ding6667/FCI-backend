package com.fci.stk.controller;

import com.fci.common.api.ApiResult;
import com.fci.stk.api.BatchSummaryVO;
import com.fci.stk.dto.vo.BatchTraceVO;
import com.fci.stk.dto.vo.LockResult;
import com.fci.stk.dto.cmd.TransferApplyCmd;
import com.fci.stk.dto.cmd.WasteRecordSaveCmd;
import com.fci.stk.service.contract.BatchLifecycleService;
import com.fci.stk.service.contract.StockContractService;
import com.fci.stk.service.contract.TransferWorkflowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 * 库存契约接口（架构文档 §2.3：InventoryService / BatchService / TransferService 方法级契约）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/contract")
@Tag(name = "库存契约（锁定/追溯/调拨）")
public class StockContractController {

	private final StockContractService stockContractService;

	private final BatchLifecycleService batchLifecycleService;

	private final TransferWorkflowService transferWorkflowService;

	@PostMapping("/inventory/lock")
	@PreAuthorize("hasAuthority('stk:inventory:manage')")
	@Operation(summary = "锁定库存（BR-03 防超卖、BR-11 近效期分摊、BR-16 T+10min 计划释放）")
	public ApiResult<List<LockResult>> lock(
			@Parameter(description = "SKU ID", example = "1") @RequestParam(required = false, defaultValue = "1") Long skuId,
			@Parameter(description = "门店ID", example = "1") @RequestParam(required = false, defaultValue = "1")
			Long storeId,
			@Parameter(description = "锁定量 kg", example = "10.000") @RequestParam(required = false, defaultValue = "10.000")
			BigDecimal quantity,
			@Parameter(description = "订单ID（订单域，逻辑外键）", example = "1") @RequestParam(required = false, defaultValue = "1")
			Long orderId,
			@Parameter(description = "订单号", example = "O20261201001") @RequestParam(required = false,
					defaultValue = "O20261201001") String orderNo) {
		return ApiResult.ok(stockContractService.lockInventory(skuId, storeId, quantity, orderId, orderNo));
	}

	@PostMapping("/inventory/deduct")
	@PreAuthorize("hasAuthority('stk:inventory:manage')")
	@Operation(summary = "扣减库存（订单已支付，锁定记录结转已扣减）")
	public ApiResult<Void> deduct(
			@Parameter(description = "订单ID", example = "1") @RequestParam(required = false, defaultValue = "1") Long orderId,
			@Parameter(description = "订单号", example = "O20261201001") @RequestParam(required = false,
					defaultValue = "O20261201001") String orderNo) {
		stockContractService.deductInventory(orderId, orderNo);
		return ApiResult.ok();
	}

	@PostMapping("/inventory/release")
	@PreAuthorize("hasAuthority('stk:inventory:manage')")
	@Operation(summary = "按订单整单释放（取消或超时，BR-16）")
	public ApiResult<Integer> release(
			@Parameter(description = "订单ID", example = "1") @RequestParam(required = false, defaultValue = "1") Long orderId,
			@Parameter(description = "释放原因", example = "超时未支付") @RequestParam(required = false,
					defaultValue = "超时未支付") String reason) {
		return ApiResult.ok(stockContractService.releaseByOrder(orderId, reason));
	}

	@GetMapping("/inventory/sellable")
	@PreAuthorize("hasAuthority('stk:inventory:view')")
	@Operation(summary = "渠道可售量（BR-10：可用量×渠道分配比例−已锁）")
	public ApiResult<BigDecimal> calcSellable(
			@Parameter(description = "SKU ID", example = "1") @RequestParam(required = false, defaultValue = "1") Long skuId,
			@Parameter(description = "门店ID", example = "1") @RequestParam(required = false, defaultValue = "1")
			Long storeId,
			@Parameter(description = "渠道编码", example = "POS") @RequestParam(required = false, defaultValue = "POS")
			String channel) {
		return ApiResult.ok(stockContractService.calcSellable(skuId, storeId, channel));
	}

	@PostMapping("/waste")
	@PreAuthorize("hasAuthority('stk:waste:manage')")
	@Operation(summary = "报损与转制入账（STK_001 须先审批、STK_002 不得超在库量）")
	public ApiResult<Long> recordWaste(@Valid @RequestBody WasteRecordSaveCmd cmd) {
		return ApiResult.ok(stockContractService.recordWaste(cmd));
	}

	@GetMapping("/batches")
	@PreAuthorize("hasAuthority('stk:batch:view')")
	@Operation(summary = "按 SKU×门店列在库批次（剩余效期升序 FIFO，BR-11）")
	public ApiResult<List<BatchSummaryVO>> listByExpiry(
			@Parameter(description = "SKU ID", example = "1") @RequestParam(required = false, defaultValue = "1") Long skuId,
			@Parameter(description = "门店ID", example = "1") @RequestParam(required = false, defaultValue = "1")
			Long storeId) {
		return ApiResult.ok(batchLifecycleService.listByExpiry(skuId, storeId));
	}

	@GetMapping("/batches/near-expiry")
	@PreAuthorize("hasAuthority('stk:batch:view')")
	@Operation(summary = "临期批次扫描（BR-13，阈值 TODO 商品域品类配置，默认 3 天）")
	public ApiResult<List<BatchSummaryVO>> scanNearExpiry(
			@Parameter(description = "门店ID", example = "1") @RequestParam(required = false, defaultValue = "1")
			Long storeId) {
		return ApiResult.ok(batchLifecycleService.scanNearExpiry(storeId));
	}

	@PostMapping("/batches/refresh-remaining-days")
	@PreAuthorize("hasAuthority('stk:batch:manage')")
	@Operation(summary = "日终刷新批次剩余效期与临期标记（BR-13）")
	public ApiResult<Integer> refreshRemainingDays() {
		return ApiResult.ok(batchLifecycleService.refreshRemainingDays());
	}

	@GetMapping("/batches/{batchNo}/trace")
	@PreAuthorize("hasAuthority('stk:batch:view')")
	@Operation(summary = "批次正反向追溯（BR-12：供应商→采购单→验收单→订单）")
	public ApiResult<BatchTraceVO> traceBatch(
			@Parameter(description = "批次号", example = "1") @PathVariable String batchNo) {
		return ApiResult.ok(batchLifecycleService.traceBatch(batchNo));
	}

	@GetMapping("/batches/{batchNo}/affected-orders")
	@PreAuthorize("hasAuthority('stk:batch:view')")
	@Operation(summary = "批次关联订单清单（召回用）")
	public ApiResult<List<Long>> listAffectedOrders(
			@Parameter(description = "批次号", example = "1") @PathVariable String batchNo) {
		return ApiResult.ok(batchLifecycleService.listAffectedOrders(batchNo));
	}

	@PostMapping("/batches/{batchNo}/stop-sale")
	@PreAuthorize("hasAuthority('stk:batch:manage')")
	@Operation(summary = "批次停售（BAT_002 状态不允许时拒绝）")
	public ApiResult<Void> markStopSale(
			@Parameter(description = "批次号", example = "1") @PathVariable String batchNo,
			@Parameter(description = "停售原因", example = "农残超标") @RequestParam(required = false,
					defaultValue = "农残超标") String reason) {
		batchLifecycleService.markStopSale(batchNo, reason);
		return ApiResult.ok();
	}

	@PostMapping("/transfers")
	@PreAuthorize("hasAuthority('stk:transfer:manage')")
	@Operation(summary = "发起调拨申请（TRF_001 可调量不足、TRF_002 效期不允许）")
	public ApiResult<String> applyTransfer(@Valid @RequestBody TransferApplyCmd cmd) {
		return ApiResult.ok(transferWorkflowService.applyTransfer(cmd));
	}

	@PostMapping("/transfers/{transferNo}/approve")
	@PreAuthorize("hasAuthority('stk:transfer:manage')")
	@Operation(summary = "调拨审批（TRF_003 超额度；审批中心 TODO 占位）")
	public ApiResult<Void> approve(
			@Parameter(description = "调拨单号", example = "1") @PathVariable String transferNo,
			@Parameter(description = "审批人ID", example = "1") @RequestParam(required = false, defaultValue = "1")
			Long approverEmpId,
			@Parameter(description = "是否通过", example = "true") @RequestParam(required = false, defaultValue = "true")
			boolean pass) {
		transferWorkflowService.approve(transferNo, approverEmpId, pass);
		return ApiResult.ok();
	}

	@PostMapping("/transfers/{transferNo}/ship")
	@PreAuthorize("hasAuthority('stk:transfer:manage')")
	@Operation(summary = "调拨出库（TRF_004，写流水 type=6）")
	public ApiResult<Void> ship(
			@Parameter(description = "调拨单号", example = "1") @PathVariable String transferNo) {
		transferWorkflowService.ship(transferNo);
		return ApiResult.ok();
	}

	@PostMapping("/transfers/{transferNo}/receive")
	@PreAuthorize("hasAuthority('stk:transfer:manage')")
	@Operation(summary = "调拨收货（TRF_005 实收超实发拒绝，差异转处理中）")
	public ApiResult<Void> receive(
			@Parameter(description = "调拨单号", example = "1") @PathVariable String transferNo,
			@Parameter(description = "实收量 kg，空则按实发", example = "50.000") @RequestParam(required = false,
					defaultValue = "50.000") BigDecimal receivedQty,
			@Parameter(description = "收货备注", example = "途中失水 0.5kg") @RequestParam(required = false,
					defaultValue = "") String remark) {
		transferWorkflowService.receive(transferNo, receivedQty, remark);
		return ApiResult.ok();
	}

	@PostMapping("/transfers/{transferNo}/diff")
	@PreAuthorize("hasAuthority('stk:transfer:manage')")
	@Operation(summary = "调拨差异处理（TRF_006，差异转报损或索赔后关闭）")
	public ApiResult<Void> handleDiff(
			@Parameter(description = "调拨单号", example = "1") @PathVariable String transferNo,
			@Parameter(description = "处置：1-报损 2-索赔 3-调整入库 4-追查", example = "2")
			@RequestParam(required = false, defaultValue = "1") Integer handleType,
			@Parameter(description = "处置说明", example = "向承运方索赔") @RequestParam(required = false,
					defaultValue = "向承运方索赔") String reason) {
		transferWorkflowService.handleDiff(transferNo, handleType == null ? null : handleType.byteValue(), reason);
		return ApiResult.ok();
	}

}