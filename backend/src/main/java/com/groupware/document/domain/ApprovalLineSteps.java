package com.groupware.document.domain;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.code.ApprovalLineStatus;
import com.groupware.document.domain.code.ApprovalProcessType;
import com.groupware.document.domain.history.ApprovalHistory;
import com.groupware.document.domain.history.DocumentEventType;
import com.groupware.document.domain.process.*;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;

public final class ApprovalLineSteps {

    private final List<ApprovalLineStep> steps;

    public ApprovalLineSteps(List<ApprovalLineStep> steps) {
        Objects.requireNonNull(steps, "steps");
        this.steps = steps.stream()
                .sorted(Comparator.comparingInt(step -> step.getStep()))
                .toList();
        boolean numberedFromOne = IntStream.range(0, this.steps.size())
                .allMatch(index -> this.steps.get(index).getStep() == index + 1);
        if (!numberedFromOne) {
            throw new IllegalArgumentException("결재 칸 번호는 1부터 빠짐없이 이어져야 합니다.");
        }
        long currentCount = this.steps.stream()
                .filter(step -> step.isCurrent())
                .count();
        if (currentCount > 1) {
            throw new IllegalArgumentException("지금 차례인 결재 칸은 하나뿐이어야 합니다.");
        }
    }

    boolean isEmpty() {
        return steps.isEmpty();
    }

    boolean approverIncludes(long employeeId) {
        return steps.stream()
                .anyMatch(step -> step.isHeldBy(employeeId));
    }

    boolean processorIncludes(long employeeId) {
        return steps.stream()
                .anyMatch(step -> step.isProcessedBy(employeeId));
    }

    Optional<Long> currentApproverEmployeeId() {
        return current().map(step -> step.getApproverEmployeeId());
    }

    ApprovalProcessType processTypeFor(long employeeId, List<Long> proxyEmployeeIds, long drafterEmployeeId) {
        return availabilityFor(employeeId, proxyEmployeeIds, drafterEmployeeId).toProcessType();
    }

    ApprovalAvailability availabilityFor(long employeeId, List<Long> proxyEmployeeIds, long drafterEmployeeId) {
        boolean proxiesOverlap = proxyEmployeeIds.size() > 1;
        if (currentStep().isHeldBy(employeeId)) {
            if (proxiesOverlap) {
                return ApprovalAvailability.SELF_WITH_PROXY_OVERLAP;
            }
            return ApprovalAvailability.SELF;
        }
        if (!proxyEmployeeIds.contains(employeeId)) {
            return ApprovalAvailability.NONE;
        }
        if (proxiesOverlap) {
            return ApprovalAvailability.PROXY_OVERLAPPED;
        }
        if (drafterEmployeeId == employeeId) {
            return ApprovalAvailability.NONE;
        }
        return ApprovalAvailability.PROXY;
    }

    private ApprovalHistory historyOf(DocumentEventType eventType, ApprovalLineStep step, ApprovalProcess process,
                                      long sessionLoginHistoryId) {
        return new ApprovalHistory(eventType, step.getStep(), process.actualApproverEmployeeId(),
                sessionLoginHistoryId);
    }

    ApprovalOutcome approveCurrent(ApprovalProcess process, long sessionLoginHistoryId) {
        ApprovalLineStep currentStep = currentStep();
        ApprovalLineStep approvedStep = currentStep.approve(process);
        Optional<ApprovalLineStep> nextStep = nextOf(currentStep);
        if (nextStep.isEmpty()) {
            return new FinalApproval(approvedStep,
                    historyOf(DocumentEventType.FINAL_APPROVED, currentStep, process, sessionLoginHistoryId));
        }
        return new ApprovalResult(approvedStep, nextStep.get().arrive(process.processedAt()),
                historyOf(DocumentEventType.APPROVED, currentStep, process, sessionLoginHistoryId));
    }

    RejectionResult rejectCurrent(ApprovalProcess process, long sessionLoginHistoryId) {
        ApprovalLineStep currentStep = currentStep();
        ApprovalLineStep rejectedStep = currentStep.reject(process);
        List<ApprovalLineStep> stoppedSteps = steps.stream()
                .filter(step -> step.isWaiting())
                .map(step -> step.stop())
                .toList();
        return new RejectionResult(rejectedStep, stoppedSteps,
                historyOf(DocumentEventType.REJECTED, currentStep, process, sessionLoginHistoryId));
    }

    boolean approvalStarted() {
        return steps.stream()
                .anyMatch(step -> step.getStatus() == ApprovalLineStatus.APPROVED);
    }

    List<ApprovalLineStep> stopForWithdrawal() {
        if (approvalStarted()) {
            throw new BusinessException(ErrorCode.APPROVAL_ALREADY_STARTED);
        }
        return steps.stream()
                .map(step -> step.stop())
                .toList();
    }

    boolean isCompletedBy(FinalApproval finalApproval) {
        Optional<ApprovalLineStep> currentStep = current();
        if (currentStep.isEmpty()) {
            return false;
        }
        ApprovalLineStep lastStep = currentStep.get();
        return lastStep.getStep() == finalApproval.approvedStep().getStep()
                && nextOf(lastStep).isEmpty()
                && steps.stream()
                .filter(step -> step != lastStep)
                .allMatch(step -> step.getStatus() == ApprovalLineStatus.APPROVED);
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
