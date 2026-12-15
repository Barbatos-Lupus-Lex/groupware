package com.groupware.document.persistence;

import com.groupware.document.domain.DocumentEventType;
import com.groupware.document.domain.DocumentHistory;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
class DocumentHistoryInsert {

    private final long documentId;
    private final int submissionRound;
    private final DocumentEventType documentEventType;
    private final long businessActorEmployeeId;
    private final long sessionLoginHistoryId;
    private final String contentHash;

    private LocalDateTime createdAt;
    private Long createdBy;

    DocumentHistoryInsert(DocumentVersionInsert documentVersion, DocumentHistory documentHistory) {
        this.documentId = documentVersion.getDocumentId();
        this.submissionRound = documentVersion.getSubmissionRound();
        this.documentEventType = documentHistory.documentEventType();
        this.businessActorEmployeeId = documentHistory.businessActorEmployeeId();
        this.sessionLoginHistoryId = documentHistory.sessionLoginHistoryId();
        this.contentHash = documentVersion.getContentHash();
    }
}
