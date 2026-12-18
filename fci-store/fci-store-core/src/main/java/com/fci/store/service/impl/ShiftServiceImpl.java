package com.fci.store.service.impl;

import com.fci.common.api.ApiResult;
import com.fci.common.exception.BizException;
import com.fci.employee.api.dto.EmployeeBrief;
import com.fci.employee.api.service.RemoteEmployeeService;
import com.fci.store.dto.cmd.CashierShiftSaveCmd;
import com.fci.store.dto.cmd.CounterShiftSaveCmd;
import com.fci.store.dto.vo.EmployeeVO;
import com.fci.store.dto.cmd.HandoverCmd;
import com.fci.store.dto.cmd.HandoverConfirmCmd;
import com.fci.store.dto.cmd.ShiftHandoverSaveCmd;
import com.fci.store.dto.cmd.ShiftScheduleCmd;
import com.fci.store.entity.Counter;
import com.fci.store.entity.CounterShift;
import com.fci.store.entity.ShiftHandover;
import com.fci.store.repository.CounterRepository;
import com.fci.store.repository.CounterShiftRepository;
import com.fci.store.repository.ShiftHandoverRepository;
import com.fci.store.service.CounterShiftService;
import com.fci.store.service.ShiftHandoverService;
import com.fci.store.service.ShiftService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShiftServiceImpl implements ShiftService {

    private final CounterShiftService counterShiftService;

    private final ShiftHandoverService shiftHandoverService;

    private final CounterRepository counterRepository;

    private final CounterShiftRepository counterShiftRepository;

    private final ShiftHandoverRepository shiftHandoverRepository;

    private final RemoteEmployeeService remoteEmployeeService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String schedule(ShiftScheduleCmd cmd) {
        Counter counter = counterRepository.findById(cmd.getCounterId())
                .orElseThrow(() -> new BizException("STR_007", "收银台未排班"));
        if (counter.getStatus() == null || counter.getStatus() != 1) {
            throw new BizException("STR_007", "收银台未排班");
        }
        if (counterShiftRepository
                .findByCounterIdAndShiftDateAndShiftTime(cmd.getCounterId(), cmd.getShiftDate(), cmd.getShiftTime())
                .isPresent()) {
            throw new BizException("COMMON_409", "收银台班次已存在");
        }

        CounterShiftSaveCmd shiftCmd = new CounterShiftSaveCmd();
        shiftCmd.setCounterId(cmd.getCounterId());
        shiftCmd.setStoreId(cmd.getStoreId());
        shiftCmd.setShiftDate(cmd.getShiftDate());
        shiftCmd.setShiftTime(cmd.getShiftTime());
        shiftCmd.setCashierEmpId(cmd.getCashierEmpId());
        shiftCmd.setScheduledBy(cmd.getScheduledBy());
        Long shiftId = counterShiftService.createShift(shiftCmd);

        CashierShiftSaveCmd detailCmd = new CashierShiftSaveCmd();
        detailCmd.setCashierEmpId(cmd.getCashierEmpId());
        detailCmd.setCounterId(cmd.getCounterId());
        detailCmd.setShiftDate(cmd.getShiftDate());
        detailCmd.setShiftTime(cmd.getShiftTime());
        detailCmd.setRemark("排班生成");
        counterShiftService.openCashierShift(detailCmd);

        return String.valueOf(shiftId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handover(HandoverCmd cmd) {
        boolean unsettled = shiftHandoverRepository.findByStoreId(cmd.getStoreId()).stream()
                .filter(h -> h.getCounter() != null
                        && Objects.equals(h.getCounter().getId(), cmd.getCounterId()))
                .filter(h -> Objects.equals(h.getShiftDate(), cmd.getShiftDate()))
                .anyMatch(h -> h.getStatus() != null && h.getStatus() == 0);
        if (unsettled) {
            throw new BizException("STR_004", "存在未日结班次");
        }

        ShiftHandoverSaveCmd saveCmd = new ShiftHandoverSaveCmd();
        saveCmd.setStoreId(cmd.getStoreId());
        saveCmd.setCounterId(cmd.getCounterId());
        saveCmd.setShiftDate(cmd.getShiftDate());
        saveCmd.setShiftTime(cmd.getShiftTime());
        saveCmd.setFromEmpId(cmd.getFromEmpId());
        saveCmd.setToEmpId(cmd.getToEmpId());
        saveCmd.setHandoverCash(cmd.getHandoverCash());
        saveCmd.setSaleAmount(cmd.getSaleAmount());
        saveCmd.setCashAmount(cmd.getCashAmount());
        saveCmd.setDiffAmount(cmd.getDiffAmount());
        saveCmd.setTicketNoList(cmd.getTicketNoList());
        Long handoverId = shiftHandoverService.create(saveCmd);

        HandoverConfirmCmd confirmCmd = new HandoverConfirmCmd();
        confirmCmd.setId(handoverId);
        confirmCmd.setToEmpId(cmd.getToEmpId());
        confirmCmd.setHandoverCash(cmd.getHandoverCash());
        confirmCmd.setSaleAmount(cmd.getSaleAmount());
        confirmCmd.setCashAmount(cmd.getCashAmount());
        confirmCmd.setDiffAmount(cmd.getDiffAmount());
        confirmCmd.setCheckerEmpId(cmd.getCheckerEmpId());
        confirmCmd.setTicketNoList(cmd.getTicketNoList());
        shiftHandoverService.confirm(confirmCmd);
    }

    @Override
    public EmployeeVO currentCashier(Long counterId, LocalDate shiftDate, String shiftTime) {
        CounterShift shift = counterShiftRepository
                .findByCounterIdAndShiftDateAndShiftTime(counterId, shiftDate, shiftTime)
                .orElseThrow(() -> new BizException("STR_007", "收银台未排班"));
        EmployeeVO vo = new EmployeeVO();
        Long empId = shift.getCashierEmpId();
        vo.setEmpId(empId);
        if (empId != null) {
            ApiResult<List<EmployeeBrief>> empResp = remoteEmployeeService.briefs(List.of(empId));
            List<EmployeeBrief> briefs = empResp == null ? null : empResp.getData();
            if (briefs != null) {
                briefs.stream()
                        .filter(brief -> Objects.equals(brief.id(), empId))
                        .findFirst()
                        .ifPresent(brief -> vo.setEmpName(brief.empName()));
            }
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeShift(Long shiftId, Long newEmpId, String reason, Long approvalId) {
        counterShiftRepository.findById(shiftId)
                .orElseThrow(() -> new BizException("COMMON_404", "排班不存在"));
        Boolean approved = queryApprovalPassed(approvalId);
        if (Boolean.FALSE.equals(approved)) {
            throw new BizException("STR_003", "换班审批未通过");
        }
        if (approved == null) {
            log.warn("审批单校验不可达，换班降级放行 shiftId={} approvalId={}", shiftId, approvalId);
        }
        CounterShiftSaveCmd cmd = new CounterShiftSaveCmd();
        cmd.setCashierEmpId(newEmpId);
        counterShiftService.changeShift(shiftId, cmd);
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
}