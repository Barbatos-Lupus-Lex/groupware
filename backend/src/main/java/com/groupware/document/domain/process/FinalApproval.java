package com.groupware.document.domain.process;

import com.groupware.document.domain.history.ApprovalHistory;
import com.groupware.document.domain.ApprovalLineStep;

import java.util.Objects;

public record FinalApproval(
        ApprovalLineStep approvedStep,
        ApprovalHistory history
) implements ApprovalOutcome {
    public FinalApproval {
        Objects.requireNonNull(approvedStep, "approvedStep");
        Objects.requireNonNull(history, "history");
    }
}
