package com.groupware.document.domain;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.form.CurrentFormVersion;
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

    public static Document draft(CurrentFormVersion formVersion,
                                 long drafterEmployeeId,
                                 String title,
                                 String body,
                                 boolean urgent,
                                 LocalDateTime now) {
        return new Document(null, DocumentStatus.DRAFT, formVersion.formVersionId(), title, drafterEmployeeId,
                formVersion.disclosureScopeType(), urgent, body, now, 0);
    }

    // DB에서 읽은 값으로 다시 만든다. persistence의 Row를 모르게 하려고 값으로 받는다
    public static Document restore(Long documentId,
                                   DocumentStatus status,
                                   long formVersionId,
                                   String title,
                                   long drafterEmployeeId,
                                   String disclosureScopeType,
                                   boolean urgent,
                                   String body,
                                   LocalDateTime workingSavedAt,
                                   int version) {
        return new Document(documentId, status, formVersionId, title, drafterEmployeeId,
                disclosureScopeType, urgent, body, workingSavedAt, version);
    }

    public void editDraft(String title, String body, boolean urgent, int expectedVersion, LocalDateTime now) {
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
