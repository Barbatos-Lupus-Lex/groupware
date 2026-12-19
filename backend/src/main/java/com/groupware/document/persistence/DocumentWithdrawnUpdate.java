package com.groupware.document.persistence;

import com.groupware.document.domain.Document;
import com.groupware.document.domain.code.DocumentStatus;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.Objects;

@Getter
class DocumentWithdrawnUpdate {

    private final long documentId;
    private final DocumentStatus status;
    private final LocalDateTime workingSavedAt;
    private final int version;

    private LocalDateTime updatedAt;
    private Long updatedBy;

    DocumentWithdrawnUpdate(Document document) {
        this.documentId = document.getDocumentId();
        this.status = document.getStatus();
        this.workingSavedAt = Objects.requireNonNull(document.getWorkingSavedAt(), "workingSavedAt");
        this.version = document.getVersion();
    }
}
