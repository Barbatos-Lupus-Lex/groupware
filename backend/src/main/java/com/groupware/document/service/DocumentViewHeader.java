package com.groupware.document.service;

import com.groupware.document.domain.DocumentStatus;

import java.time.LocalDateTime;

record DocumentViewHeader(
        long documentId,
        String documentNo,
        String title,
        DocumentStatus documentStatus,
        String formName,
        boolean urgent,
        Integer submissionRound,
        String drafterName,
        String drafterDepartmentName,
        String drafterGradeName,
        String drafterDutyName,
        LocalDateTime lastSubmittedAt,
        LocalDateTime completedAt,
        String body
) {
}
