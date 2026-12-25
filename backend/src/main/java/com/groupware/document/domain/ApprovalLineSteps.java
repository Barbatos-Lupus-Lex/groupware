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

//한 문서의 결재선 전체를 담고, 그 결재선에 대한 질문에 답하고, 승인, 반려, 회수하면 각 단계가 어떻게 바뀌는지
//계산하는 일급 컬렉션이다.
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
            throw new IllegalArgumentException("결재 단계 번호는 1부터 빠짐없이 이어져야 합니다.");
        }
        long currentCount = this.steps.stream()
                .filter(step -> step.isCurrent())
                .count();
        if (currentCount > 1) {
            throw new IllegalArgumentException("지금 차례인 결재 단계는 하나뿐이어야 합니다.");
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

    long currentApproverEmployeeId() {
        return currentStep().getApproverEmployeeId();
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

    ApprovalOutcome approveCurrent(ApprovalProcess process, long sessionLoginHistoryId) {
        ApprovalLineStep currentStep = currentStep();
        ApprovalLineStep approvedStep = currentStep.approve(process);
        Optional<ApprovalLineStep> nextStep = findNextStep(currentStep);

        if (nextStep.isEmpty()) {
            ApprovalHistory history = historyOf(DocumentEventType.FINAL_APPROVED, currentStep, process,
                    sessionLoginHistoryId);
            return new FinalApproval(approvedStep, history);
        }

        ApprovalLineStep arrivedStep = nextStep.get().arrive(process.processedAt());
        ApprovalHistory history = historyOf(DocumentEventType.APPROVED, currentStep, process, sessionLoginHistoryId);
        return new ApprovalResult(approvedStep, arrivedStep, history);
    }

    RejectionResult rejectCurrent(ApprovalProcess process, long sessionLoginHistoryId) {
        ApprovalLineStep currentStep = currentStep();
        ApprovalLineStep rejectedStep = currentStep.reject(process);
        List<ApprovalLineStep> stoppedSteps = steps.stream()
                .filter(step -> step.isWaiting())
                .map(step -> step.stop())
                .toList();
        ApprovalHistory history = historyOf(DocumentEventType.REJECTED, currentStep, process, sessionLoginHistoryId);
        return new RejectionResult(rejectedStep, stoppedSteps, history);
    }

    List<ApprovalLineStep> stopForWithdrawal() {
        if (approvalStarted()) {
            throw new BusinessException(ErrorCode.APPROVAL_ALREADY_STARTED);
        }
        return steps.stream()
                .map(step -> step.stop())
                .toList();
    }

    boolean approvalStarted() {
        return steps.stream()
                .anyMatch(step -> step.getStatus() == ApprovalLineStatus.APPROVED);
    }

    boolean isCompletedBy(FinalApproval finalApproval) {
        ApprovalLineStep currentStep = currentStep();
        if (currentStep.getStep() != finalApproval.approvedStep().getStep()) {
            return false;
        }
        if (findNextStep(currentStep).isPresent()) {
            return false;
        }
        return steps.stream()
                .filter(step -> step != currentStep)
                .allMatch(step -> step.getStatus() == ApprovalLineStatus.APPROVED);
    }

    ApprovalLineStep currentStep() {
        return steps.stream()
                .filter(step -> step.isCurrent())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("결재 중인 문서에 지금 차례인 결재 단계가 없습니다."));
    }

    Optional<ApprovalLineStep> findNextStep(ApprovalLineStep currentStep) {
        int nextStepNumber = currentStep.getStep() + 1;
        return steps.stream()
                .filter(step -> step.getStep() == nextStepNumber)
                .findFirst();
    }

    private ApprovalHistory historyOf(DocumentEventType eventType, ApprovalLineStep step, ApprovalProcess process,
                                      long sessionLoginHistoryId) {
        return new ApprovalHistory(eventType, step.getStep(), process.actualApproverEmployeeId(),
                sessionLoginHistoryId);
    }
}
