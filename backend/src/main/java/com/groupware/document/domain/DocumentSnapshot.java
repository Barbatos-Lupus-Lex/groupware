package com.groupware.document.domain;

import com.groupware.document.domain.code.DocumentStatus;

import java.time.LocalDateTime;
import java.util.Objects;

public record DocumentSnapshot(
        Long documentId,
        DocumentStatus status,
        long formVersionId,
        String title,
        long drafterEmployeeId,
        String disclosureScopeType,
        boolean urgent,
        String body,
        LocalDateTime workingSavedAt,
        int version,
        Integer submissionRound,
        Long draftDepartmentId,
        Long managingDepartmentId,
        LocalDateTime lastSubmittedAt
) {
    public DocumentSnapshot {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(disclosureScopeType, "disclosureScopeType");
    }
}
