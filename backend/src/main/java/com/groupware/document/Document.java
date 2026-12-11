package com.groupware.document;

import lombok.Getter;

import java.time.LocalDateTime;
import java.util.Objects;

@Getter
public class Document {

    private Long documentId;

    private final DocumentStatus status;
    private final long formVersionId;
    private final String title;
    private final long drafterEmployeeId;
    private final String disclosureScopeType;
    private final boolean urgent;
    private final String body;
    private final LocalDateTime workingSavedAt;
    private final int version;
    private LocalDateTime createdAt;
    private Long createdBy;
    private LocalDateTime updatedAt;
    private Long updatedBy;

    private Document(
            DocumentStatus status,
            long formVersionId,
            String title,
            long drafterEmployeeId,
            String disclosureScopeType,
            boolean urgent,
            String body,
            LocalDateTime workingSavedAt,
            int version
    ) {
        this.status = Objects.requireNonNull(status);
        this.formVersionId = formVersionId;
        this.title = Objects.requireNonNull(title);
        this.drafterEmployeeId = drafterEmployeeId;
        this.disclosureScopeType = Objects.requireNonNull(disclosureScopeType);
        this.urgent = urgent;
        this.body = Objects.requireNonNull(body);
        this.workingSavedAt = Objects.requireNonNull(workingSavedAt);
        this.version = version;
    }

    public static Document draft(CurrentFormVersion formVersion,
                                 long drafterEmployeeId,
                                 String title,
                                 String body,
                                 boolean urgent,
                                 LocalDateTime now) {
        return new Document(DocumentStatus.DRAFT, formVersion.formVersionId(), title, drafterEmployeeId,
                formVersion.disclosureScopeType(), urgent, body, now, 0);
    }

}
