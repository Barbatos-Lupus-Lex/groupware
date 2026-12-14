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
    // 첫 상신 전에는 비어 있고, 상신할 때마다 1씩 오른다
    private final Integer submissionRound;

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
            int version,
            Integer submissionRound
    ) {
        this.documentId = documentId;
        this.status = Objects.requireNonNull(status);
        this.formVersionId = formVersionId;
        this.title = Objects.requireNonNull(title);
        this.drafterEmployeeId = drafterEmployeeId;
        this.disclosureScopeType = Objects.requireNonNull(disclosureScopeType);
        this.urgent = urgent;
        this.body = body;
        this.workingSavedAt = workingSavedAt;
        this.version = version;
        this.submissionRound = submissionRound;
        requireWorkingContentWhileDraft();
    }

    public static Document draft(CurrentFormVersion formVersion,
                                 long drafterEmployeeId,
                                 String title,
                                 String body,
                                 boolean urgent,
                                 LocalDateTime now) {
        return new Document(null, DocumentStatus.DRAFT, formVersion.formVersionId(), title, drafterEmployeeId,
                formVersion.disclosureScopeType(), urgent, body, now, 0, null);
    }

    // DB에서 읽은 값으로 다시 만든다.
    public static Document restore(Long documentId,
                                   DocumentStatus status,
                                   long formVersionId,
                                   String title,
                                   long drafterEmployeeId,
                                   String disclosureScopeType,
                                   boolean urgent,
                                   String body,
                                   LocalDateTime workingSavedAt,
                                   int version,
                                   Integer submissionRound) {
        return new Document(documentId, status, formVersionId, title, drafterEmployeeId,
                disclosureScopeType, urgent, body, workingSavedAt, version, submissionRound);
    }

    public void editDraft(String title, String body, boolean urgent, int expectedVersion, LocalDateTime now) {
        checkUnchangedDraft(expectedVersion);
        this.title = Objects.requireNonNull(title);
        this.body = Objects.requireNonNull(body);
        this.urgent = urgent;
        this.workingSavedAt = Objects.requireNonNull(now);
    }

    // 상신에 필요한 조회를 하기 전에 부른다
    public void checkSubmittableBy(long employeeId, int expectedVersion) {
        if (drafterEmployeeId != employeeId) {
            // 기안자가 아니면 문서가 있는지도 알리지 않는다
            throw new BusinessException(ErrorCode.DOCUMENT_NOT_FOUND);
        }
        checkUnchangedDraft(expectedVersion);
    }

    private void checkUnchangedDraft(int expectedVersion) {
        if (status != DocumentStatus.DRAFT) {
            throw new BusinessException(ErrorCode.DOCUMENT_NOT_DRAFT);
        }
        if (version != expectedVersion) {
            throw new BusinessException(ErrorCode.DOCUMENT_VERSION_CONFLICT);
        }
    }

    // 작업본은 임시저장 동안만 있다. 상신하면 작업본을 비우므로 상신한 문서는 비어 있어도 된다
    private void requireWorkingContentWhileDraft() {
        if (status == DocumentStatus.DRAFT) {
            Objects.requireNonNull(body, "body");
            Objects.requireNonNull(workingSavedAt, "workingSavedAt");
        }
    }
}
