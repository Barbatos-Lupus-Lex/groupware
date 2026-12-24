package com.groupware.document.service.approval;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RejectDocumentRequest(
        @NotNull
        Integer submissionRound,
        @NotBlank
        @Size(max = 1000)
        String opinion
) {
    public RejectDocumentRequest {
        if (opinion != null) {
            opinion = opinion.strip();
        }
    }
}
