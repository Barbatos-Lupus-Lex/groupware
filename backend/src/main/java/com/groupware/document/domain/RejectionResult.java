package com.groupware.document.domain;

import java.util.List;
import java.util.Objects;

public record RejectionResult(
        ApprovalLineStep rejectedStep,
        List<ApprovalLineStep> stoppedSteps,
        ApprovalHistory history
) {
    public RejectionResult {
        Objects.requireNonNull(rejectedStep, "rejectedStep");
        Objects.requireNonNull(history, "history");
        stoppedSteps = List.copyOf(stoppedSteps);
    }
}
