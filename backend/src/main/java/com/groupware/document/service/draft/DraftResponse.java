package com.groupware.document.service.draft;

import com.groupware.document.domain.code.DocumentStatus;

import java.time.LocalDateTime;

public record DraftResponse(
        long documentId,
        DocumentStatus documentStatus,
        long formId,
        String formName,
        String title,
        WorkingContent workingContent,
        boolean urgent,
        int version,
        Integer submissionRound,
        LocalDateTime workingSavedAt
) {

    static DraftResponse from(DraftRow row) {
        return new DraftResponse(
                row.documentId(),
                row.documentStatus(),
                row.formId(),
                row.formName(),
                row.title(),
                new WorkingContent(row.body()),
                row.urgent(),
                row.version(),
                row.submissionRound(),
                row.workingSavedAt()
        );
    }
}
