package com.groupware.document.service.approval;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ApproveDocumentRequest(
        @NotNull
        Integer submissionRound,
        @Size(max = 1000)
        String opinion
) {
    public ApproveDocumentRequest {
        if (opinion != null && opinion.isBlank()) {
            opinion = null;
        }
    }
}
