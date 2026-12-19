package com.groupware.document.service.reject;

import com.groupware.document.domain.code.DocumentStatus;

public record DocumentRejectedResponse(
        long documentId,
        DocumentStatus status,
        int submissionRound
) {
}
