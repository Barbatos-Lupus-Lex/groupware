package com.groupware.document.domain;

import java.util.Objects;

public record ApprovalStep(
        int step,
        String stepDepartmentName,
        String stepDutyName,
        Long originalApproverEmployeeId,
        Long approverEmployeeId

) {

    public ApprovalStep {
        if (step < 1) {
            throw new IllegalArgumentException("결재 칸의 차례는 1부터 시작합니다.");
        }
        Objects.requireNonNull(stepDepartmentName, "stepDepartmentName");
        Objects.requireNonNull(originalApproverEmployeeId, "originalApproverEmployeeId");
        Objects.requireNonNull(approverEmployeeId, "approverEmployeeId");
    }

    boolean hasApprover(Long employeeId) {
        return approverEmployeeId.equals(employeeId);
    }
}
