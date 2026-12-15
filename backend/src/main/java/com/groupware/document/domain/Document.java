package com.groupware.document.domain;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.form.ApprovalRule;
import com.groupware.form.CurrentFormVersion;
import com.groupware.organization.EmployeeAffiliation;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Getter
public class Document {

    private Long documentId;

    private DocumentStatus status;
    private long formVersionId;
    private final long drafterEmployeeId;
    private String disclosureScopeType;
    private final int version;
    // 첫 상신 전에는 비어 있고, 상신할 때마다 1씩 오른다
    private Integer submissionRound;
    private Long draftDepartmentId;
    private Long managingDepartmentId;
    private LocalDateTime lastSubmittedAt;

    //editDraft로만 변경한다.
    private String title;
    private String body;
    private boolean urgent;
    private LocalDateTime workingSavedAt;

    private List<ApprovalLineStep> approvalLineSteps = List.of();
    private DocumentVersion newVersion;
    private DocumentHistory newHistory;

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
            Integer submissionRound,
            Long draftDepartmentId,
            Long managingDepartmentId,
            LocalDateTime lastSubmittedAt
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
        this.draftDepartmentId = draftDepartmentId;
        this.managingDepartmentId = managingDepartmentId;
        this.lastSubmittedAt = lastSubmittedAt;
        requireWorkingContentWhileDraft();
    }

    public static Document draft(CurrentFormVersion formVersion,
                                 long drafterEmployeeId,
                                 String title,
                                 String body,
                                 boolean urgent,
                                 LocalDateTime now) {
        return new Document(null, DocumentStatus.DRAFT, formVersion.formVersionId(), title, drafterEmployeeId,
                formVersion.disclosureScopeType(), urgent, body, now, 0, null, null, null, null);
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
                                   Integer submissionRound,
                                   Long draftDepartmentId,
                                   Long managingDepartmentId,
                                   LocalDateTime lastSubmittedAt) {
        return new Document(documentId, status, formVersionId, title, drafterEmployeeId,
                disclosureScopeType, urgent, body, workingSavedAt, version, submissionRound,
                draftDepartmentId, managingDepartmentId, lastSubmittedAt);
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

    public void submit(CurrentFormVersion latestFormVersion,
                       ApprovalRule approvalRule,
                       EmployeeAffiliation drafterAffiliation,
                       ApprovalLine approvalLine,
                       long sessionLoginHistoryId,
                       LocalDateTime submittedAt) {
        if (status != DocumentStatus.DRAFT) {
            throw new BusinessException(ErrorCode.DOCUMENT_NOT_DRAFT);
        }
        int round = submissionRound == null ? 1 : submissionRound + 1;
        DrafterSignature drafterSignature = new DrafterSignature(drafterAffiliation.employeeName(),
                drafterAffiliation.departmentName(), drafterAffiliation.gradeName(), drafterAffiliation.dutyTitle());

        this.newVersion = new DocumentVersion(round, latestFormVersion.formVersionId(), body,
                DocumentVersion.CURRENT_RENDERER_VERSION, approvalRule.approvalRuleId(), null, drafterSignature);
        this.approvalLineSteps = approvalLine.toApprovalLineSteps(submittedAt);
        this.newHistory = new DocumentHistory(DocumentEventType.SUBMITTED, drafterEmployeeId, sessionLoginHistoryId);

        this.status = DocumentStatus.IN_PROGRESS;
        this.formVersionId = latestFormVersion.formVersionId();
        this.disclosureScopeType = latestFormVersion.disclosureScopeType();
        this.submissionRound = round;
        this.lastSubmittedAt = submittedAt;
        if (draftDepartmentId == null) {
            this.draftDepartmentId = drafterAffiliation.departmentId();
            this.managingDepartmentId = drafterAffiliation.departmentId();
        }
        this.body = null;
        this.workingSavedAt = null;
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
