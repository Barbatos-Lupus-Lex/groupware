package com.groupware.document.service;

import com.groupware.document.domain.DocumentStatus;

public record DocumentWithdrawnResponse(
        long documentId,
        DocumentStatus status,
        int submissionRound
) {
}
