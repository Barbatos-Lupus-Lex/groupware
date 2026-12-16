package com.groupware.document.domain;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class ApprovalLineSteps {

    private final List<ApprovalLineStep> steps;

    public ApprovalLineSteps(List<ApprovalLineStep> steps) {
        Objects.requireNonNull(steps, "steps");
        this.steps = steps.stream()
                .sorted(Comparator.comparingInt(step -> step.getStep()))
                .toList();
        long currentCount = this.steps.stream()
                .filter(step -> step.isCurrent())
                .count();
        if (currentCount > 1) {
            throw new IllegalArgumentException("지금 차례인 결재 칸은 하나뿐이어야 합니다.");
        }
    }

    boolean approverIncludes(long employeeId) {
        return steps.stream()
                .anyMatch(step -> step.isHeldBy(employeeId));
    }

    Optional<Long> currentApproverEmployeeId() {
        return current().map(step -> step.getApproverEmployeeId());
    }

    ApprovalProcessType processTypeFor(long employeeId, List<Long> proxyEmployeeIds, long drafterEmployeeId) {
        if (currentStep().isHeldBy(employeeId)) {
            return ApprovalProcessType.SELF;
        }
        if (!proxyEmployeeIds.contains(employeeId)) {
            throw new BusinessException(ErrorCode.NOT_APPROVAL_TURN);
        }
        if (proxyEmployeeIds.size() > 1) {
            throw new BusinessException(ErrorCode.PROXY_ASSIGNMENT_OVERLAPPED);
        }
        if (drafterEmployeeId == employeeId) {
            throw new BusinessException(ErrorCode.NOT_APPROVAL_TURN);
        }
        return ApprovalProcessType.PROXY;
    }

    ApprovalResult approveCurrent(ApprovalProcess process, long sessionLoginHistoryId) {
        ApprovalLineStep currentStep = currentStep();
        ApprovalLineStep nextStep = nextOf(currentStep)
                .orElseThrow(() -> new IllegalStateException("마지막 결재 칸의 승인은 아직 만들지 않았습니다."));
        ApprovalHistory history = new ApprovalHistory(DocumentEventType.APPROVED, currentStep.getStep(),
                process.actualApproverEmployeeId(), sessionLoginHistoryId);
        return new ApprovalResult(currentStep.approve(process), nextStep.arrive(process.processedAt()), history);
    }

    Optional<ApprovalLineStep> current() {
        return steps.stream()
                .filter(step -> step.isCurrent())
                .findFirst();
    }

    Optional<ApprovalLineStep> nextOf(ApprovalLineStep step) {
        int nextStep = step.getStep() + 1;
        return steps.stream()
                .filter(candidate -> candidate.getStep() == nextStep)
                .findFirst();
    }

    private ApprovalLineStep currentStep() {
        return current()
                .orElseThrow(() -> new IllegalStateException("결재 중인 문서에 지금 차례인 결재 칸이 없습니다."));
    }
}
