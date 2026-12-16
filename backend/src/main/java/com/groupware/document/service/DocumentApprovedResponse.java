package com.groupware.document.service;

import com.groupware.document.domain.DocumentStatus;

public record DocumentApprovedResponse(
        long documentId,
        DocumentStatus status,
        int submissionRound,
        String documentNo
) {
}
