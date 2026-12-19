package com.groupware.document.service.withdraw;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record WithdrawDocumentRequest(
        @NotNull
        Integer submissionRound,
        @Size(max = 1000)
        String reason
) {
    public WithdrawDocumentRequest {
        if (reason != null) {
            reason = reason.strip();
            if (reason.isEmpty()) {
                reason = null;
            }
        }
    }
}
