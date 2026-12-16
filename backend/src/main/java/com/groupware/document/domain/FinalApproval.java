package com.groupware.document.domain;

import java.util.Objects;

public record FinalApproval(
        ApprovalLineStep approvedStep,
        ApprovalHistory history
) implements ApprovalOutcome{
    public FinalApproval {
        Objects.requireNonNull(approvedStep, "approvedStep");
        Objects.requireNonNull(history, "history");
    }
}
