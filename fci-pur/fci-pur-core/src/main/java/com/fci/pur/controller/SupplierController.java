package com.fci.pur.controller;

import com.fci.common.api.ApiResult;
import com.fci.pur.dto.cmd.CertificateSaveCmd;
import com.fci.pur.dto.cmd.SupplierSaveCmd;
import com.fci.pur.dto.vo.SupplierCertificateVO;
import com.fci.pur.dto.vo.SupplierVO;
import com.fci.pur.service.SupplierService;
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

import java.util.List;

/**
 * 供应商档案接口（REQ-SCM-006、UC-PUR-001/UC-PUR-007）。
 *
 * @author fci
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/suppliers")
@Tag(name = "供应商档案")
public class SupplierController {

	private final SupplierService supplierService;

	@PostMapping
	@Operation(summary = "新建或修改供应商档案（编码唯一）")
	@PreAuthorize("hasAuthority('pur:supplier:manage')")
	public ApiResult<Long> save(@Valid @RequestBody SupplierSaveCmd cmd) {
		return ApiResult.ok(supplierService.save(cmd));
	}

	@GetMapping("/{id}")
	@Operation(summary = "供应商详情（含证照清单）")
	@PreAuthorize("hasAuthority('pur:supplier:view')")
	public ApiResult<SupplierVO> getById(
			@Parameter(description = "供应商ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(supplierService.getById(id));
	}

	@GetMapping
	@Operation(summary = "供应商列表（按名称关键词与合作状态筛选）")
	@PreAuthorize("hasAuthority('pur:supplier:view')")
	public ApiResult<List<SupplierVO>> list(
			@Parameter(description = "名称关键词", example = "果源")
			@RequestParam(required = false, defaultValue = "") String keyword,
			@Parameter(description = "合作状态：0-暂停 1-合作中 2-黑名单", example = "1")
			@RequestParam(required = false, defaultValue = "1") Integer coopStatus) {
		return ApiResult.ok(supplierService.list(keyword, coopStatus == null ? null : coopStatus.byteValue()));
	}

	@GetMapping("/{id}/qualification")
	@Operation(summary = "资质校验（BR-09，缺失或过期即阻断下单与验收）")
	@PreAuthorize("hasAuthority('pur:supplier:view')")
	public ApiResult<com.fci.pur.api.SupplierQualificationVO> checkQualification(
			@Parameter(description = "供应商ID", example = "1") @PathVariable Long id,

			@Parameter(description = "需校验的证照类型，缺省校验全部必备类型", example = "QUARANTINE")
			@RequestParam(required = false, defaultValue = "QUARANTINE") List<String> certTypes) {
		return ApiResult.ok(supplierService.checkQualification(id, certTypes));
	}

	@PostMapping("/certificates")
	@Operation(summary = "新建或修改证照记录")
	@PreAuthorize("hasAuthority('pur:supplier:manage')")
	public ApiResult<Long> saveCertificate(@Valid @RequestBody CertificateSaveCmd cmd) {
		return ApiResult.ok(supplierService.saveCertificate(cmd));
	}

	@GetMapping("/{id}/certificates")
	@Operation(summary = "证照清单（含剩余有效天数）")
	@PreAuthorize("hasAuthority('pur:supplier:view')")
	public ApiResult<List<SupplierCertificateVO>> listCertificates(
			@Parameter(description = "供应商ID", example = "1") @PathVariable Long id) {
		return ApiResult.ok(supplierService.listCertificates(id));
	}

	@GetMapping("/certificates/expiring")
	@Operation(summary = "证照到期预警（默认 30 天内）")
	@PreAuthorize("hasAuthority('pur:supplier:view')")
	public ApiResult<List<SupplierCertificateVO>> expiring(
			@Parameter(description = "预警窗口天数", example = "30")
			@RequestParam(required = false, defaultValue = "30") Integer days) {
		return ApiResult.ok(supplierService.listExpiring(days));
	}

}