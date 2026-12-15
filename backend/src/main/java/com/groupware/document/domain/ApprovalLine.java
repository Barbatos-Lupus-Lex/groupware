package com.groupware.document.domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public final class ApprovalLine {

    private final List<ApprovalStep> steps = new ArrayList<>();

    ApprovalLine() {
    }

    //윗 직급의 결재
    void addSeat(ApprovalLineDepartment department, ApprovalCandidate holder) {
        if (isLastApprover(holder)) {
            ApprovalStep last = steps.removeLast();
            steps.add(department.stepHeldBy(last.step(), holder));
            return;
        }
        //앞 결재자와 다른 사람이라면, 다음 차례에 새 결재 칸을 하나 붙인다.
        steps.add(department.stepHeldBy(steps.size() + 1, holder));
    }

    //기안자 본인의 결재
    void addSelfApproval(ApprovalLineDepartment department, ApprovalLineDrafter drafter) {
        steps.add(department.selfApprovalStep(steps.size() + 1, drafter));
    }

    boolean isEmpty() {
        return steps.isEmpty();
    }

    public List<ApprovalStep> steps() {
        return List.copyOf(steps);
    }

    List<ApprovalLineStep> toApprovalLineSteps(LocalDateTime submittedAt) {
        ApprovalLineStep currentStep = ApprovalLineStep.current(steps.getFirst(), submittedAt);
        Stream<ApprovalLineStep> waitingSteps = steps.stream()
                .skip(1)
                .map(step -> ApprovalLineStep.waiting(step));
        return Stream.concat(Stream.of(currentStep), waitingSteps).toList();
    }


    private boolean isLastApprover(ApprovalCandidate holder) {
        return !steps.isEmpty() && steps.getLast().hasApprover(holder.employeeId());
    }

}
