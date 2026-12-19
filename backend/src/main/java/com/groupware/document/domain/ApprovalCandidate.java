package com.groupware.document.domain;

import com.groupware.document.domain.code.ApproverType;

import java.util.Objects;

/**
 * 한 부서의 결재를 맡을 수 있는 후보(부서장, 부부서장, 직무대리)와 기준일의 휴직여부
 */
public record ApprovalCandidate(Long employeeId, boolean onLeave, ApproverType approverType) {
    public ApprovalCandidate {
        Objects.requireNonNull(employeeId, "employeeId");
        Objects.requireNonNull(approverType, "approverType");
    }

    /**
     * 휴직 중이 아니고, 기안자 본인이 아니면, 이 기안자의 문서를 결재할 수 있다.
     */
    boolean canApproveFor(ApprovalLineDrafter drafter) {
        return !onLeave && !drafter.isSameEmployee(employeeId);
    }

    //후보자가 자격을 들고 다니게 하고, 위 부서에서 왔을 때의 자격으로 바꾸는 메서드
    ApprovalCandidate asParentHead() {
        return new ApprovalCandidate(employeeId, onLeave, ApproverType.PARENT_HEAD);
    }
}
