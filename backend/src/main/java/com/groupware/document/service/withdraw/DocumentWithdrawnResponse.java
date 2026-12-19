package com.groupware.document.service.withdraw;

import com.groupware.document.domain.code.DocumentStatus;

public record DocumentWithdrawnResponse(
        long documentId,
        DocumentStatus status,
        int submissionRound
) {
}
