package com.groupware.document.domain;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.code.ApproverType;
import com.groupware.organization.ActingEmployee;
import com.groupware.organization.ChainDepartment;
import com.groupware.organization.DepartmentType;
import com.groupware.organization.DutyType;
import com.groupware.organization.SeatHolder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record ApprovalLineDepartment(
        ChainDepartment department,
        List<SeatHolder> seatHolders,
        List<ActingEmployee> actingEmployees
) {

    public ApprovalLineDepartment {
        Objects.requireNonNull(department, "department");
        Objects.requireNonNull(seatHolders, "seatHolders");
        Objects.requireNonNull(actingEmployees, "actingEmployees");
        long departmentId = department.departmentId();
        seatHolders = seatHolders.stream()
                .filter(holder -> holder.departmentId() == departmentId)
                .toList();
        actingEmployees = actingEmployees.stream()
                .filter(acting -> acting.departmentId() == departmentId)
                .sorted(Comparator.comparingInt(acting -> acting.priority()))
                .toList();
        long heads = seatHolders.stream().filter(holder -> holder.dutyType() == DutyType.HEAD).count();
        long deputyHeads = seatHolders.stream().filter(holder -> holder.dutyType() == DutyType.DEPUTY_HEAD).count();
        if (heads > 1 || deputyHeads > 1) {
            throw new BusinessException(ErrorCode.APPROVAL_LINE_UNAVAILABLE);
        }
    }

    Optional<ApprovalCandidate> seatHolderFor(ApprovalLineDrafter drafter) {
        return candidatesInSeatOrder().stream()
                .filter(candidate -> candidate.canApproveFor(drafter))
                .findFirst();
    }

    boolean isAtLeast(DepartmentType level) {
        return department.departmentType().isAtLeast(level);
    }

    ApprovalStep stepHeldBy(int step, ApprovalCandidate holder) {
        return new ApprovalStep(step, department.departmentName(), department.departmentType(),
                department.departmentType().titleOf(DutyType.HEAD), originalApproverOf(holder), holder.employeeId(),
                holder.approverType());
    }

    ApprovalStep selfApprovalStep(int step, ApprovalLineDrafter drafter) {
        return new ApprovalStep(step, department.departmentName(), department.departmentType(),
                drafter.seatTitleIn(department.departmentType()), drafter.employeeId(), drafter.employeeId(),
                ApproverType.DRAFTER);
    }

    private List<ApprovalCandidate> candidatesInSeatOrder() {
        List<ApprovalCandidate> candidates = new ArrayList<>();
        seatHolderOf(DutyType.HEAD).ifPresent(head -> candidates.add(
                new ApprovalCandidate(head.employeeId(), head.onLeave(), ApproverType.HEAD)));
        actingEmployees.forEach(acting -> candidates.add(
                new ApprovalCandidate(acting.actingEmployeeId(), acting.onLeave(), ApproverType.ACTING)));
        seatHolderOf(DutyType.DEPUTY_HEAD).ifPresent(deputyHead -> candidates.add(
                new ApprovalCandidate(deputyHead.employeeId(), deputyHead.onLeave(), ApproverType.DEPUTY_HEAD)));
        return candidates;
    }

    private Optional<SeatHolder> seatHolderOf(DutyType dutyType) {
        return seatHolders.stream()
                .filter(holder -> holder.dutyType() == dutyType)
                .findFirst();
    }

    private Long originalApproverOf(ApprovalCandidate holder) {
        return seatHolderOf(DutyType.HEAD)
                .filter(head -> head.onLeave())
                .map(head -> head.employeeId())
                .orElse(holder.employeeId());
    }
}
