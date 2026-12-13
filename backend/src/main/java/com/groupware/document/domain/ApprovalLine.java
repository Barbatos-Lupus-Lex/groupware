package com.groupware.document.domain;

import java.util.ArrayList;
import java.util.List;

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

    //기안자 보인의 결재
    void addSelfApproval(ApprovalLineDepartment department, ApprovalLineDrafter drafter) {
        steps.add(department.selfApprovalStep(steps.size() + 1, drafter));
    }

    boolean isEmpty() {
        return steps.isEmpty();
    }

    public List<ApprovalStep> steps() {
        return List.copyOf(steps);
    }

    private boolean isLastApprover(ApprovalCandidate holder) {
        return !steps.isEmpty() && steps.getLast().hasApprover(holder.employeeId());
    }

}
