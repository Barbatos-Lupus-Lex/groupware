package com.groupware.document;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.Objects;

@Getter
public class Document {

    private Long documentId;

    private final DocumentStatus status;
    private final long formVersionId;
    private final long drafterEmployeeId;
    private final String disclosureScopeType;
    private final int version;

    //editDraft로만 변경한다.
    private String title;
    private String body;
    private boolean urgent;
    private LocalDateTime workingSavedAt;

    //insert 직전에 AuditColumnInterceptor가 채운다. 생성자에서 정하지 않으므로 final이 아니다
    private LocalDateTime createdAt;
    private Long createdBy;
    private LocalDateTime updatedAt;
    private Long updatedBy;

    private Document(
            Long documentId,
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
        this.documentId = documentId;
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

    static Document draft(CurrentFormVersion formVersion,
                          long drafterEmployeeId,
                          String title,
                          String body,
                          boolean urgent,
                          LocalDateTime now) {
        return new Document(null, DocumentStatus.DRAFT, formVersion.formVersionId(), title, drafterEmployeeId,
                formVersion.disclosureScopeType(), urgent, body, now, 0);
    }

    static Document restore(DocumentRow row) {
        return new Document(row.documentId(), row.documentStatus(), row.formVersionId(), row.title(),
                row.drafterEmployeeId(), row.disclosureScopeType(), row.urgent(), row.body(),
                row.workingSavedAt(), row.version());
    }

    void editDraft(String title, String body, boolean urgent, int expectedVersion, LocalDateTime now) {
        if (status != DocumentStatus.DRAFT) {
            throw new BusinessException(ErrorCode.DOCUMENT_NOT_DRAFT);
        }
        if (version != expectedVersion) {
            throw new BusinessException(ErrorCode.DOCUMENT_VERSION_CONFLICT);
        }
        this.title = Objects.requireNonNull(title);
        this.body = Objects.requireNonNull(body);
        this.urgent = urgent;
        this.workingSavedAt = Objects.requireNonNull(now);
    }


}
