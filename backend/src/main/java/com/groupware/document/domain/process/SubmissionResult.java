package com.groupware.document.domain.process;

import com.groupware.document.domain.ApprovalLineStep;
import com.groupware.document.domain.history.DocumentHistory;
import com.groupware.document.domain.value.DocumentVersion;

import java.util.List;
import java.util.Objects;

public record SubmissionResult(
        DocumentVersion newVersion,
        List<ApprovalLineStep> approvalLineSteps,
        DocumentHistory history
) {
    public SubmissionResult {
        Objects.requireNonNull(newVersion, "newVersion");
        Objects.requireNonNull(history, "history");
        approvalLineSteps = List.copyOf(approvalLineSteps);
        if (approvalLineSteps.isEmpty()) {
            throw new IllegalArgumentException("상신하면 저장할 결재 칸이 있어야 합니다.");
        }
    }
}
