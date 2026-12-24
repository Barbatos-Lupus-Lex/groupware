package com.groupware.document.service.approval;

import com.groupware.document.domain.code.DocumentStatus;

public record DocumentApprovedResponse(
        long documentId,
        DocumentStatus status,
        int submissionRound,
        String documentNo
) {
}
