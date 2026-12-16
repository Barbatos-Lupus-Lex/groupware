package com.groupware.document.domain;

import com.groupware.organization.ActingEmployee;
import com.groupware.organization.ChainDepartment;
import com.groupware.organization.DepartmentType;
import com.groupware.organization.SeatHolder;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class ApprovalLineDepartments {

    private final List<ApprovalLineDepartment> departments;

    public ApprovalLineDepartments(List<ChainDepartment> chain,
                                   List<SeatHolder> seatHolders,
                                   List<ActingEmployee> actingEmployees) {
        if (chain == null || chain.isEmpty()) {
            throw new IllegalArgumentException("결재선을 만들 부서가 없습니다.");
        }
        this.departments = chain.stream()
                .sorted(Comparator.comparingInt(department -> department.depth()))
                .map(department -> new ApprovalLineDepartment(department, seatHolders, actingEmployees))
                .toList();
    }

    public ApprovalLine createApprovalLine(ApprovalLineDrafter drafter, DepartmentType decisionLevel) {
        int start = firstSeatIndex(drafter);
        int end = lastSeatIndex(decisionLevel, start);

        ApprovalLine approvalLine = new ApprovalLine();
        for (int index = start; index <= end; index++) {
            ApprovalLineDepartment department = departments.get(index);
            seatHolderFrom(index, drafter)
                    .ifPresent(holder -> approvalLine.addSeat(department, holder));
        }

        if (approvalLine.isEmpty()) {
            approvalLine.addSelfApproval(departments.getFirst(), drafter);
        }

        return approvalLine;
    }

    private int firstSeatIndex(ApprovalLineDrafter drafter) {
        if (drafter.isHead()) {
            return 1;
        }
        return 0;
    }

    private int lastSeatIndex(DepartmentType decisionLevel, int start) {
        return Math.min(Math.max(decisionIndex(decisionLevel), start), departments.size() - 1);
    }

    private int decisionIndex(DepartmentType decisionLevel) {
        for (int index = 0; index < departments.size(); index++) {
            if (departments.get(index).isAtLeast(decisionLevel)) {
                return index;
            }
        }
        return departments.size() - 1;
    }

    private Optional<ApprovalCandidate> seatHolderFrom(int index, ApprovalLineDrafter drafter) {
        return departments.get(index).seatHolderFor(drafter)
                .or(() -> parentSeatHolderFrom(index + 1, drafter));
    }

    private Optional<ApprovalCandidate> parentSeatHolderFrom(int index, ApprovalLineDrafter drafter) {
        return departments.subList(index, departments.size()).stream()
                .map(department -> department.seatHolderFor(drafter))
                .flatMap(holder -> holder.stream())
                .findFirst()
                .map(holder -> holder.asParentHead());
    }

}
