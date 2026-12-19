package com.groupware.document.domain.process;

import com.groupware.document.domain.ApprovalLineStep;
import com.groupware.document.domain.history.DocumentHistory;

import java.util.List;
import java.util.Objects;

public record WithdrawalResult(
        List<ApprovalLineStep> stoppedSteps,
        DocumentHistory history
) {
    public WithdrawalResult {
        Objects.requireNonNull(history, "history");
        stoppedSteps = List.copyOf(stoppedSteps);
        if (stoppedSteps.isEmpty()) {
            throw new IllegalArgumentException("회수하면 중단할 결재 칸이 있어야 합니다.");
        }
    }
}
