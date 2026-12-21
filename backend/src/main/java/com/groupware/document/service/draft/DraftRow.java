package com.groupware.document.service.draft;

import com.groupware.document.domain.code.DocumentStatus;

import java.time.LocalDateTime;

record DraftRow(
        long documentId,
        DocumentStatus documentStatus,
        long formId,
        String formName,
        String title,
        String body,
        boolean urgent,
        int version,
        Integer submissionRound,
        LocalDateTime workingSavedAt
) {
}
