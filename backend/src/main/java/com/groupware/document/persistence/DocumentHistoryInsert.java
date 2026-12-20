package com.groupware.document.persistence;

import com.groupware.document.domain.history.ApprovalHistory;
import com.groupware.document.domain.history.DocumentEventType;
import com.groupware.document.domain.history.DocumentHistory;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.Objects;

@Getter
class DocumentHistoryInsert {

    private final long documentId;
    private final int submissionRound;
    private final Integer step;
    private final DocumentEventType documentEventType;
    private final String reason;
    private final long businessActorEmployeeId;
    private final long sessionLoginHistoryId;
    private final String contentHash;

    private LocalDateTime createdAt;
    private Long createdBy;

    static DocumentHistoryInsert submission(DocumentVersionInsert documentVersion, DocumentHistory documentHistory) {
        return new DocumentHistoryInsert(documentVersion.getDocumentId(), documentVersion.getSubmissionRound(), null,
                documentHistory.documentEventType(), documentHistory.reason(),
                documentHistory.businessActorEmployeeId(), documentHistory.sessionLoginHistoryId(),
                documentVersion.getContentHash());
    }

    static DocumentHistoryInsert documentEvent(long documentId, int submissionRound, DocumentHistory documentHistory) {
        return new DocumentHistoryInsert(documentId, submissionRound, null, documentHistory.documentEventType(),
                documentHistory.reason(), documentHistory.businessActorEmployeeId(),
                documentHistory.sessionLoginHistoryId(), null);
    }

    static DocumentHistoryInsert approval(long documentId,
                                          int submissionRound,
                                          ApprovalHistory approvalHistory,
                                          String versionContentHash) {
        return new DocumentHistoryInsert(documentId, submissionRound, approvalHistory.step(),
                approvalHistory.documentEventType(), null, approvalHistory.businessActorEmployeeId(),
                approvalHistory.sessionLoginHistoryId(), versionContentHash);
    }

    private DocumentHistoryInsert(long documentId,
                                  int submissionRound,
                                  Integer step,
                                  DocumentEventType documentEventType,
                                  String reason,
                                  long businessActorEmployeeId,
                                  long sessionLoginHistoryId,
                                  String versionContentHash) {
        this.documentId = documentId;
        this.submissionRound = submissionRound;
        this.step = step;
        this.documentEventType = documentEventType;
        this.reason = reason;
        this.businessActorEmployeeId = businessActorEmployeeId;
        this.sessionLoginHistoryId = sessionLoginHistoryId;
        this.contentHash = documentEventType.carriesContentHash()
                ? Objects.requireNonNull(versionContentHash, "versionContentHash")
                : null;
    }
}
