package com.groupware.document.service.box;

import com.groupware.document.domain.code.DocumentStatus;

import java.time.LocalDateTime;

record MyDocumentRow(
        long documentId,
        String documentNo,
        String title,
        String formName,
        DocumentStatus documentStatus,
        boolean urgent,
        Integer submissionRound,
        LocalDateTime lastSubmittedAt,
        LocalDateTime completedAt,
        LocalDateTime updatedAt,
        String currentApproverName,
        LocalDateTime currentArrivedAt,
        boolean approvalStarted
) {
    boolean isWithdrawable() {
        return documentStatus == DocumentStatus.IN_PROGRESS && !approvalStarted;
    }
}
