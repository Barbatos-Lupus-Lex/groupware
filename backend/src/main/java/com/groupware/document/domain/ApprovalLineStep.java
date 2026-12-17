package com.groupware.document.domain;

import com.groupware.organization.DepartmentType;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.Objects;

@Getter
public class ApprovalLineStep {

    private final int step;
    private final String stepDepartmentName;
    private final DepartmentType stepDepartmentType;
    private final String stepDutyName;
    private final long originalApproverEmployeeId;
    private final long approverEmployeeId;
    private final ApproverType approverType;
    private final ApprovalLineStatus status;
    private final LocalDateTime arrivedAt;
    private final ApprovalProcess process;

    private ApprovalLineStep(ApprovalStep approvalStep, ApprovalLineStatus status, LocalDateTime arrivedAt) {
        this.step = approvalStep.step();
        this.stepDepartmentName = approvalStep.stepDepartmentName();
        this.stepDepartmentType = approvalStep.stepDepartmentType();
        this.stepDutyName = approvalStep.stepDutyName();
        this.originalApproverEmployeeId = approvalStep.originalApproverEmployeeId();
        this.approverEmployeeId = approvalStep.approverEmployeeId();
        this.approverType = approvalStep.approverType();
        this.status = status;
        this.arrivedAt = arrivedAt;
        this.process = null;
    }

    private ApprovalLineStep(ApprovalLineStep source, ApprovalLineStatus status, LocalDateTime arrivedAt,
                             ApprovalProcess process) {
        this.step = source.step;
        this.stepDepartmentName = source.stepDepartmentName;
        this.stepDepartmentType = source.stepDepartmentType;
        this.stepDutyName = source.stepDutyName;
        this.originalApproverEmployeeId = source.originalApproverEmployeeId;
        this.approverEmployeeId = source.approverEmployeeId;
        this.approverType = source.approverType;
        this.status = status;
        this.arrivedAt = arrivedAt;
        this.process = process;
    }

    static ApprovalLineStep current(ApprovalStep approvalStep, LocalDateTime arrivedAt) {
        Objects.requireNonNull(arrivedAt, "arrivedAt");
        return new ApprovalLineStep(approvalStep, ApprovalLineStatus.CURRENT, arrivedAt);
    }

    static ApprovalLineStep waiting(ApprovalStep approvalStep) {
        return new ApprovalLineStep(approvalStep, ApprovalLineStatus.WAITING, null);
    }

    public static ApprovalLineStep restore(ApprovalStep approvalStep, ApprovalLineStatus status,
                                           LocalDateTime arrivedAt) {
        Objects.requireNonNull(status, "status");
        return new ApprovalLineStep(approvalStep, status, arrivedAt);
    }

    boolean isCurrent() {
        return status == ApprovalLineStatus.CURRENT;
    }

    boolean isWaiting() {
        return status == ApprovalLineStatus.WAITING;
    }

    boolean isHeldBy(long employeeId) {
        return approverEmployeeId == employeeId;
    }

    ApprovalLineStep approve(ApprovalProcess process) {
        Objects.requireNonNull(process, "process");
        if (status != ApprovalLineStatus.CURRENT) {
            throw new IllegalStateException("지금 차례인 결재 칸만 승인할 수 있습니다.");
        }
        return new ApprovalLineStep(this, ApprovalLineStatus.APPROVED, arrivedAt, process);
    }

    ApprovalLineStep reject(ApprovalProcess process) {
        Objects.requireNonNull(process, "process");
        if (status != ApprovalLineStatus.CURRENT) {
            throw new IllegalStateException("지금 차례인 결재 칸만 반려할 수 있습니다.");
        }
        boolean withoutReason = process.opinion() == null;
        if (withoutReason) {
            throw new IllegalArgumentException("반려하려면 사유가 있어야 합니다.");
        }
        return new ApprovalLineStep(this, ApprovalLineStatus.REJECTED, arrivedAt, process);
    }

    ApprovalLineStep stop() {
        boolean unfinished = status == ApprovalLineStatus.WAITING || status == ApprovalLineStatus.CURRENT;
        if (!unfinished) {
            throw new IllegalStateException("끝난 결재 칸은 중단할 수 없습니다.");
        }
        return new ApprovalLineStep(this, ApprovalLineStatus.STOPPED, arrivedAt, null);
    }

    ApprovalLineStep arrive(LocalDateTime arrivedAt) {
        Objects.requireNonNull(arrivedAt, "arrivedAt");
        if (status != ApprovalLineStatus.WAITING) {
            throw new IllegalStateException("기다리는 결재 칸에만 차례가 올 수 있습니다.");
        }
        return new ApprovalLineStep(this, ApprovalLineStatus.CURRENT, arrivedAt, null);
    }

}
