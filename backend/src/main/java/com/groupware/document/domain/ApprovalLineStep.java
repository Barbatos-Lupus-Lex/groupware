package com.groupware.document.domain;

import lombok.Getter;

import java.time.LocalDateTime;
import java.util.Objects;

@Getter
public class ApprovalLineStep {

    private final int step;
    private final String stepDepartmentName;
    private final String stepDutyName;
    private final long originalApproverEmployeeId;
    private final long approverEmployeeId;
    private final ApprovalLineStatus status;
    private final LocalDateTime arrivedAt;

    private ApprovalLineStep(ApprovalStep approvalStep, ApprovalLineStatus status, LocalDateTime arrivedAt) {
        this.step = approvalStep.step();
        this.stepDepartmentName = approvalStep.stepDepartmentName();
        this.stepDutyName = approvalStep.stepDutyName();
        this.originalApproverEmployeeId = approvalStep.originalApproverEmployeeId();
        this.approverEmployeeId = approvalStep.approverEmployeeId();
        this.status = status;
        this.arrivedAt = arrivedAt;
    }

    static ApprovalLineStep current(ApprovalStep approvalStep, LocalDateTime arrivedAt) {
        Objects.requireNonNull(arrivedAt, "arrivedAt");
        return new ApprovalLineStep(approvalStep, ApprovalLineStatus.CURRENT, arrivedAt);
    }

    static ApprovalLineStep waiting(ApprovalStep approvalStep) {
        return new ApprovalLineStep(approvalStep, ApprovalLineStatus.WAITING, null);
    }

}
