package com.groupware.document.domain;

import java.util.Objects;

/**
 * 결재 재리를 맡을 수 있는 사람(부서장, 부부서장, 직무대리)
 */
public record ApprovalCandidate(Long employeeId, boolean onLeave) {
    public ApprovalCandidate {
        Objects.requireNonNull(employeeId, "employeeId");
    }

    /**
     * 휴직 중이 아니고, 기안자 본인이 아니면, 이 기안자의 문서를 결재할 수 있다.
     */
    boolean canApproveFor(ApprovalLineDrafter drafter) {
        return !onLeave && !drafter.isSameEmployee(employeeId);
    }
}
