package com.groupware.document.persistence;

import com.groupware.document.domain.Document;
import com.groupware.document.domain.code.DocumentStatus;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.Objects;

@Getter
class DocumentCompletedUpdate {

    private final long documentId;
    private final DocumentStatus status;
    private final String documentNo;
    private final LocalDateTime completedAt;
    private final int version;

    private LocalDateTime updatedAt;
    private Long updatedBy;

    DocumentCompletedUpdate(Document document) {
        this.documentId = document.getDocumentId();
        this.status = document.getStatus();
        this.documentNo = Objects.requireNonNull(document.getDocumentNumber(), "documentNumber").value();
        this.completedAt = Objects.requireNonNull(document.getCompletedAt(), "completedAt");
        this.version = document.getVersion();
    }
}
