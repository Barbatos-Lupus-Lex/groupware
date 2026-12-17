package com.groupware.document.persistence;

import lombok.Getter;

import java.time.LocalDateTime;

@Getter
class ApprovalLineStoppedUpdate {

    private final long documentId;
    private final int submissionRound;

    private LocalDateTime updatedAt;
    private Long updatedBy;

    ApprovalLineStoppedUpdate(long documentId, int submissionRound) {
        this.documentId = documentId;
        this.submissionRound = submissionRound;
    }
}
