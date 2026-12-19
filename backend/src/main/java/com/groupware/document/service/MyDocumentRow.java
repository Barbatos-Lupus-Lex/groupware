package com.groupware.document.service;

import com.groupware.document.domain.DocumentStatus;

import java.time.LocalDateTime;

record MyDocumentRow(
        long documentId,
        String documentNo,
        String title,
        String formName,
        DocumentStatus documentStatus,
        boolean urgent,
        LocalDateTime lastSubmittedAt,
        LocalDateTime completedAt,
        LocalDateTime updatedAt,
        String currentApproverName,
        LocalDateTime currentArrivedAt
) {
}
