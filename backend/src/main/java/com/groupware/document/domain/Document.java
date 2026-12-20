package com.groupware.document.domain;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.code.AccessBasisType;
import com.groupware.document.domain.code.ApprovalProcessType;
import com.groupware.document.domain.code.DocumentStatus;
import com.groupware.document.domain.history.DocumentEventType;
import com.groupware.document.domain.history.DocumentHistory;
import com.groupware.document.domain.process.*;
import com.groupware.document.domain.value.DocumentNumber;
import com.groupware.document.domain.value.DocumentVersion;
import com.groupware.document.domain.value.DrafterSignature;
import com.groupware.form.ApprovalRule;
import com.groupware.form.CurrentFormVersion;
import com.groupware.organization.EmployeeAffiliation;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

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
    private DocumentNumber documentNumber;
    private LocalDateTime completedAt;

    //editDraft로만 변경한다.
    private String title;
    private String body;
    private boolean urgent;
    private LocalDateTime workingSavedAt;

    private List<ApprovalLineStep> approvalLineSteps = List.of();
    private DocumentVersion newVersion;
    private DocumentHistory newHistory;

    private final ApprovalLineSteps currentRoundSteps;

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
            LocalDateTime lastSubmittedAt,
            ApprovalLineSteps currentRoundSteps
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
        this.currentRoundSteps = Objects.requireNonNull(currentRoundSteps, "currentRoundSteps");
        requireWorkingContentWhileDraft();
    }

    public static Document draft(CurrentFormVersion formVersion,
                                 long drafterEmployeeId,
                                 String title,
                                 String body,
                                 boolean urgent,
                                 LocalDateTime now) {
        return new Document(null, DocumentStatus.DRAFT, formVersion.formVersionId(), title, drafterEmployeeId,
                formVersion.disclosureScopeType(), urgent, body, now, 0, null, null, null, null,
                new ApprovalLineSteps(List.of()));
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
        return restoreWithCurrentRoundSteps(documentId, status, formVersionId, title, drafterEmployeeId,
                disclosureScopeType, urgent, body, workingSavedAt, version, submissionRound,
                draftDepartmentId, managingDepartmentId, lastSubmittedAt, new ApprovalLineSteps(List.of()));
    }

    public static Document restoreWithCurrentRoundSteps(Long documentId,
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
                                                        LocalDateTime lastSubmittedAt,
                                                        ApprovalLineSteps currentRoundSteps) {
        return new Document(documentId, status, formVersionId, title, drafterEmployeeId,
                disclosureScopeType, urgent, body, workingSavedAt, version, submissionRound,
                draftDepartmentId, managingDepartmentId, lastSubmittedAt, currentRoundSteps);
    }

    public void editDraft(String title, String body, boolean urgent, int expectedVersion, LocalDateTime now) {
        checkUnchangedEditable(expectedVersion);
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

    public void checkResubmittableBy(long employeeId, int expectedVersion) {
        if (drafterEmployeeId != employeeId) {
            throw new BusinessException(ErrorCode.DOCUMENT_NOT_FOUND);
        }
        checkUnchangedRejected(expectedVersion);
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
        startNextRound(latestFormVersion, approvalRule, drafterAffiliation, approvalLine,
                DocumentEventType.SUBMITTED, sessionLoginHistoryId, submittedAt);
    }

    public void resubmit(CurrentFormVersion latestFormVersion,
                         ApprovalRule approvalRule,
                         EmployeeAffiliation drafterAffiliation,
                         ApprovalLine approvalLine,
                         long sessionLoginHistoryId,
                         LocalDateTime resubmittedAt) {
        if (status != DocumentStatus.REJECTED) {
            throw new BusinessException(ErrorCode.DOCUMENT_NOT_REJECTED);
        }
        startNextRound(latestFormVersion, approvalRule, drafterAffiliation, approvalLine,
                DocumentEventType.RESUBMITTED, sessionLoginHistoryId, resubmittedAt);
    }

    private void startNextRound(CurrentFormVersion latestFormVersion,
                                ApprovalRule approvalRule,
                                EmployeeAffiliation drafterAffiliation,
                                ApprovalLine approvalLine,
                                DocumentEventType eventType,
                                long sessionLoginHistoryId,
                                LocalDateTime submittedAt) {
        int round = submissionRound == null ? 1 : submissionRound + 1;
        DrafterSignature drafterSignature = new DrafterSignature(drafterAffiliation.employeeName(),
                drafterAffiliation.departmentName(), drafterAffiliation.gradeName(), drafterAffiliation.dutyTitle());

        this.newVersion = new DocumentVersion(round, latestFormVersion.formVersionId(), body,
                DocumentVersion.CURRENT_RENDERER_VERSION, approvalRule.approvalRuleId(), null, drafterSignature);
        this.approvalLineSteps = approvalLine.toApprovalLineSteps(submittedAt);
        this.newHistory = new DocumentHistory(eventType, drafterEmployeeId, sessionLoginHistoryId);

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

    public Optional<Long> currentApproverEmployeeId() {
        if (status != DocumentStatus.IN_PROGRESS) {
            return Optional.empty();
        }
        return currentRoundSteps.currentApproverEmployeeId();
    }

    public ApprovalProcessType checkApprovableBy(long employeeId, int expectedSubmissionRound,
                                                 List<Long> proxyEmployeeIds) {
        if (!isRelatedTo(employeeId, proxyEmployeeIds)) {
            throw new BusinessException(ErrorCode.DOCUMENT_NOT_FOUND);
        }
        checkInProgress();
        if (submissionRound != expectedSubmissionRound) {
            throw new BusinessException(ErrorCode.DOCUMENT_RESUBMITTED);
        }
        return currentRoundSteps.processTypeFor(employeeId, proxyEmployeeIds, drafterEmployeeId);
    }

    public DocumentViewer checkViewableBy(long employeeId, List<Long> proxyEmployeeIds) {
        if (status == DocumentStatus.DRAFT && drafterEmployeeId != employeeId) {
            throw new BusinessException(ErrorCode.DOCUMENT_NOT_FOUND);
        }
        AccessBasisType accessBasis = accessBasisOf(employeeId, proxyEmployeeIds)
                .orElseThrow(() -> new BusinessException(ErrorCode.DOCUMENT_NOT_FOUND));
        return new DocumentViewer(accessBasis, availabilityFor(employeeId, proxyEmployeeIds),
                isWithdrawableBy(employeeId), isEditableBy(employeeId));
    }

    public Optional<DocumentViewLog> recordView(
            DocumentViewer viewer,
            Optional<LocalDateTime> lastViewedAt,
            LocalDateTime viewedAt) {
        if (submissionRound == null) {
            return Optional.empty();
        }
        LocalDateTime windowStart = viewedAt.minus(DocumentViewLog.REOPEN_WINDOW);
        boolean reopenedWithinWindow = lastViewedAt
                .filter(lastViewed -> lastViewed.isAfter(windowStart))
                .isPresent();
        if (reopenedWithinWindow) {
            return Optional.empty();
        }
        return Optional.of(new DocumentViewLog(submissionRound, viewer.accessBasis()));
    }

    public ApprovalOutcome approve(ApprovalProcess process, long sessionLoginHistoryId) {
        checkInProgress();
        return currentRoundSteps.approveCurrent(process, sessionLoginHistoryId);
    }

    public RejectionResult reject(ApprovalProcess process, long sessionLoginHistoryId) {
        checkInProgress();
        RejectionResult result = currentRoundSteps.rejectCurrent(process, sessionLoginHistoryId);
        this.status = DocumentStatus.REJECTED;
        this.workingSavedAt = process.processedAt();
        return result;
    }

    public WithdrawalResult withdraw(Withdrawal withdrawal, long sessionLoginHistoryId) {
        if (drafterEmployeeId != withdrawal.employeeId()) {
            throw new BusinessException(ErrorCode.DOCUMENT_NOT_FOUND);
        }
        checkInProgress();
        if (submissionRound != withdrawal.submissionRound()) {
            throw new BusinessException(ErrorCode.DOCUMENT_RESUBMITTED);
        }
        WithdrawalResult result = new WithdrawalResult(currentRoundSteps.stopForWithdrawal(),
                new DocumentHistory(DocumentEventType.WITHDRAWN, drafterEmployeeId, sessionLoginHistoryId,
                        withdrawal.reason()));
        this.status = DocumentStatus.DRAFT;
        this.workingSavedAt = withdrawal.withdrawnAt();
        return result;
    }

    public void complete(FinalApproval finalApproval, DocumentNumber documentNumber) {
        Objects.requireNonNull(finalApproval, "finalApproval");
        Objects.requireNonNull(documentNumber, "documentNumber");
        if (status != DocumentStatus.IN_PROGRESS || !currentRoundSteps.isCompletedBy(finalApproval)) {
            throw new IllegalStateException("마지막 결재 칸을 승인한 결재 중 문서만 완료할 수 있습니다.");
        }
        LocalDateTime approvedAt = finalApproval.approvedStep().getProcess().processedAt();
        if (documentNumber.year() != approvedAt.getYear()) {
            throw new IllegalStateException("문서 번호의 연도는 완료한 해와 같아야 합니다.");
        }
        this.status = DocumentStatus.COMPLETED;
        this.documentNumber = documentNumber;
        this.completedAt = approvedAt;
    }

    private Optional<AccessBasisType> accessBasisOf(long employeeId, List<Long> proxyEmployeeIds) {
        if (drafterEmployeeId == employeeId) {
            return Optional.of(AccessBasisType.DRAFTER);
        }
        if (currentRoundSteps.approverIncludes(employeeId) || currentRoundSteps.processorIncludes(employeeId)) {
            return Optional.of(AccessBasisType.APPROVAL_LINE);
        }
        if (proxyEmployeeIds.contains(employeeId)) {
            return Optional.of(AccessBasisType.PROXY);
        }
        return Optional.empty();
    }

    private boolean isWithdrawableBy(long employeeId) {
        return drafterEmployeeId == employeeId
                && status == DocumentStatus.IN_PROGRESS
                && !currentRoundSteps.approvalStarted();
    }

    private boolean isEditableBy(long employeeId) {
        return drafterEmployeeId == employeeId && isEditable();
    }

    private boolean isRelatedTo(long employeeId, List<Long> proxyEmployeeIds) {
        return accessBasisOf(employeeId, proxyEmployeeIds).isPresent();
    }

    private ApprovalAvailability availabilityFor(long employeeId, List<Long> proxyEmployeeIds) {
        if (status != DocumentStatus.IN_PROGRESS) {
            return ApprovalAvailability.NONE;
        }
        return currentRoundSteps.availabilityFor(employeeId, proxyEmployeeIds, drafterEmployeeId);
    }

    private void checkInProgress() {
        if (status != DocumentStatus.IN_PROGRESS) {
            throw new BusinessException(ErrorCode.DOCUMENT_NOT_IN_PROGRESS);
        }
    }

    private void checkUnchangedDraft(int expectedVersion) {
        if (status != DocumentStatus.DRAFT) {
            throw new BusinessException(ErrorCode.DOCUMENT_NOT_DRAFT);
        }
        checkUnchangedVersion(expectedVersion);
    }

    private void checkUnchangedEditable(int expectedVersion) {
        if (!isEditable()) {
            throw new BusinessException(ErrorCode.DOCUMENT_NOT_DRAFT);
        }
        checkUnchangedVersion(expectedVersion);
    }

    private void checkUnchangedRejected(int expectedVersion) {
        if (status != DocumentStatus.REJECTED) {
            throw new BusinessException(ErrorCode.DOCUMENT_NOT_REJECTED);
        }
        checkUnchangedVersion(expectedVersion);
    }

    private void checkUnchangedVersion(int expectedVersion) {
        if (version != expectedVersion) {
            throw new BusinessException(ErrorCode.DOCUMENT_VERSION_CONFLICT);
        }
    }

    private boolean isEditable() {
        return status == DocumentStatus.DRAFT || status == DocumentStatus.REJECTED;
    }

    // 작업본은 임시저장 동안만 있다. 상신하면 작업본을 비우므로 상신한 문서는 비어 있어도 된다
    private void requireWorkingContentWhileDraft() {
        if (isEditable()) {
            Objects.requireNonNull(body, "body");
            Objects.requireNonNull(workingSavedAt, "workingSavedAt");
        }
    }
}
