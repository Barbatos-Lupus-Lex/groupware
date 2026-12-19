package com.groupware.document.domain.process;

import com.groupware.document.domain.history.ApprovalHistory;
import com.groupware.document.domain.ApprovalLineStep;

import java.util.Objects;

public record ApprovalResult(
        ApprovalLineStep approvedStep,
        ApprovalLineStep arrivedStep,
        ApprovalHistory history
) implements ApprovalOutcome {
    public ApprovalResult {
        Objects.requireNonNull(approvedStep, "approvedStep");
        Objects.requireNonNull(arrivedStep, "arrivedStep");
        Objects.requireNonNull(history, "history");
    }
}
