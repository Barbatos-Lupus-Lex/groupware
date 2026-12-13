package com.groupware.document.domain;

import com.groupware.organization.DepartmentType;
import com.groupware.organization.DutyType;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record ApprovalLineDepartment(
        String departmentName,
        DepartmentType departmentType,
        ApprovalCandidate head,
        ApprovalCandidate deputyHead,
        List<ApprovalCandidate> actingCandidates
) {

    public ApprovalLineDepartment {
        Objects.requireNonNull(departmentName, "departmentName");
        Objects.requireNonNull(departmentType, "departmentType");
        actingCandidates = actingCandidates == null ? List.of() : List.copyOf(actingCandidates);
    }

    Optional<ApprovalCandidate> seatHolderFor(ApprovalLineDrafter drafter) {
        return candidatesInSeatOrder().stream()
                .filter(candidate -> candidate.canApproveFor(drafter))
                .findFirst();
    }

    boolean isAtLeast(DepartmentType level) {
        return departmentType.isAtLeast(level);
    }

    ApprovalStep stepHeldBy(int step, ApprovalCandidate holder) {
        return new ApprovalStep(step, departmentName, departmentType.titleOf(DutyType.HEAD), originalApproverOf(holder), holder.employeeId());
    }

    ApprovalStep selfApprovalStep(int step, ApprovalLineDrafter drafter) {
        return new ApprovalStep(step, departmentName, drafter.dutyTitleIn(departmentType), drafter.employeeId(), drafter.employeeId());
    }

    private List<ApprovalCandidate> candidatesInSeatOrder() {
        List<ApprovalCandidate> candidates = new ArrayList<>();
        if (head != null) {
            candidates.add(head);
        }
        candidates.addAll(actingCandidates);
        if (deputyHead != null) {
            candidates.add(deputyHead);
        }
        return candidates;
    }

    private Long originalApproverOf(ApprovalCandidate holder) {
        if (head != null && head.onLeave()) {
            return head.employeeId();
        }
        return holder.employeeId();
    }
}
