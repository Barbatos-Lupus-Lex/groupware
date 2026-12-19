package com.groupware.document.persistence;

import com.groupware.document.domain.code.AccessBasisType;
import com.groupware.document.domain.DocumentViewLog;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
class DocumentViewLogInsert {

    private final long documentId;
    private final int submissionRound;
    private final AccessBasisType accessBasisType;

    private LocalDateTime createdAt;
    private Long createdBy;

    DocumentViewLogInsert(long documentId, DocumentViewLog documentViewLog) {
        this.documentId = documentId;
        this.submissionRound = documentViewLog.submissionRound();
        this.accessBasisType = documentViewLog.accessBasis();
    }
}
