package com.groupware.document.domain;

import java.util.Objects;

public record ApprovalResult(
        ApprovalLineStep approvedStep,
        ApprovalLineStep arrivedStep,
        ApprovalHistory history
) implements ApprovalOutcome{
    public ApprovalResult {
        Objects.requireNonNull(approvedStep, "approvedStep");
        Objects.requireNonNull(arrivedStep, "arrivedStep");
        Objects.requireNonNull(history, "history");
    }
}
