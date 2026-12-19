package com.groupware.document.domain;

import com.groupware.document.domain.code.ApproverType;
import com.groupware.organization.DepartmentType;

import java.util.Objects;

public record ApprovalStep(
        int step,
        String stepDepartmentName,
        DepartmentType stepDepartmentType,
        String stepDutyName,
        Long originalApproverEmployeeId,
        Long approverEmployeeId,
        ApproverType approverType
) {

    public ApprovalStep {
        if (step < 1) {
            throw new IllegalArgumentException("결재 칸의 차례는 1부터 시작합니다.");
        }
        Objects.requireNonNull(stepDepartmentName, "stepDepartmentName");
        Objects.requireNonNull(stepDepartmentType, "stepDepartmentType");
        Objects.requireNonNull(originalApproverEmployeeId, "originalApproverEmployeeId");
        Objects.requireNonNull(approverEmployeeId, "approverEmployeeId");
        Objects.requireNonNull(approverType, "approverType");
    }
}
