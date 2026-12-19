package com.groupware.document.service.submit;

import com.groupware.document.domain.code.DocumentStatus;

public record DocumentSubmittedResponse(
        long documentId,
        DocumentStatus status,
        int submissionRound
) {
}
