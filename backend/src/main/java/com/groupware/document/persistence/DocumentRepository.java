package com.groupware.document.persistence;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.*;
import com.groupware.document.domain.code.DocumentStatus;
import com.groupware.document.domain.process.ApprovalResult;
import com.groupware.document.domain.process.FinalApproval;
import com.groupware.document.domain.process.RejectionResult;
import com.groupware.document.domain.process.WithdrawalResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class DocumentRepository {

    private final DocumentMapper documentMapper;
    private final DocumentVersionMapper documentVersionMapper;
    private final ApprovalLineMapper approvalLineMapper;
    private final DocumentHistoryMapper documentHistoryMapper;
    private final DocumentViewLogMapper documentViewLogMapper;

    public Long save(Document document) {
        documentMapper.insert(document);
        return document.getDocumentId();
    }

    // 문서 레코드에 락을 건다.
    public Optional<Document> findById(long documentId) {
        return documentMapper.findById(documentId)
                .map(row -> toDocument(row));
    }

    public Optional<Document> findForApproval(long documentId) {
        return documentMapper.findById(documentId)
                .map(row -> toDocumentWithCurrentRoundSteps(row));
    }

    // 보기용으로 문서 찾기
    // 열람 근거(기안자인지, 결재선에 있는지, 대결자인지)로써 사용되며, 결재 가능 여부, 회수 가능 여부를 결정하는 데 쓴다.
    public Optional<Document> findForView(long documentId) {
        return documentMapper.findForView(documentId)
                .map(row -> toDocumentWithCurrentRoundSteps(row));
    }

    public Optional<Long> findManagingDepartmentId(long documentId) {
        return documentMapper.findManagingDepartmentId(documentId);
    }

    public Optional<Document> findByIdAndDrafter(long documentId, long drafterEmployeeId) {
        return documentMapper.findByIdAndDrafter(documentId, drafterEmployeeId)
                .map(row -> toDocument(row));
    }

    private Document toDocument(DocumentRow row) {
        return Document.restore(row.documentId(), row.documentStatus(), row.formVersionId(), row.title(),
                row.drafterEmployeeId(), row.disclosureScopeType(), row.urgent(), row.body(),
                row.workingSavedAt(), row.version(), row.submissionRound(),
                row.draftDepartmentId(), row.managingDepartmentId(), row.lastSubmittedAt());
    }

    private Document toDocumentWithCurrentRoundSteps(DocumentRow row) {
        ApprovalLineSteps currentRoundSteps = new ApprovalLineSteps(findCurrentRoundSteps(row));
        return Document.restoreWithCurrentRoundSteps(row.documentId(), row.documentStatus(), row.formVersionId(),
                row.title(), row.drafterEmployeeId(), row.disclosureScopeType(), row.urgent(), row.body(),
                row.workingSavedAt(), row.version(), row.submissionRound(),
                row.draftDepartmentId(), row.managingDepartmentId(), row.lastSubmittedAt(), currentRoundSteps);
    }

    private List<ApprovalLineStep> findCurrentRoundSteps(DocumentRow row) {
        if (row.submissionRound() == null) {
            return List.of();
        }
        return approvalLineMapper.findByRound(row.documentId(), row.submissionRound()).stream()
                .map(line -> toApprovalLineStep(line))
                .toList();
    }

    private ApprovalLineStep toApprovalLineStep(ApprovalLineRow row) {
        ApprovalStep approvalStep = new ApprovalStep(row.step(), row.stepDepartmentName(), row.stepDepartmentType(),
                row.stepDutyName(), row.originalApproverEmployeeId(), row.approverEmployeeId(), row.approverType());
        return ApprovalLineStep.restore(approvalStep, row.approvalLineStatus(), row.arrivedAt(),
                row.actualApproverEmployeeId());
    }

    public int updateDraft(Document document) {
        int updatedRows = documentMapper.updateDraft(document);
        if (updatedRows != 1) {
            throw new BusinessException(ErrorCode.DOCUMENT_VERSION_CONFLICT);
        }

        return document.getVersion() + 1;
    }

    public void saveSubmission(Document document) {
        DocumentVersionInsert documentVersion = new DocumentVersionInsert(document.getDocumentId(), document.getNewVersion());
        documentVersionMapper.insert(documentVersion);
        for (ApprovalLineStep approvalLineStep : document.getApprovalLineSteps()) {
            approvalLineMapper.insert(new ApprovalLineInsert(documentVersion, approvalLineStep));
        }
        documentHistoryMapper.insert(new DocumentHistoryInsert(documentVersion, document.getNewHistory()));
        updateSubmittedDocument(document);
    }

    private void updateSubmittedDocument(Document document) {
        int updatedRows = documentMapper.updateSubmission(document);
        if (updatedRows != 1) {
            throw new BusinessException(ErrorCode.DOCUMENT_VERSION_CONFLICT);
        }
    }

    public void saveApproval(Document document, ApprovalResult result) {
        long documentId = document.getDocumentId();
        int submissionRound = document.getSubmissionRound();
        int approvedRows = approvalLineMapper.updateApproved(
                new ApprovalLineProcessedUpdate(documentId, submissionRound, result.approvedStep()));
        if (approvedRows != 1) {
            throw new BusinessException(ErrorCode.NOT_APPROVAL_TURN);
        }
        int arrivedRows = approvalLineMapper.updateArrived(
                new ApprovalLineArrivedUpdate(documentId, submissionRound, result.arrivedStep()));
        if (arrivedRows != 1) {
            throw new IllegalStateException("다음 결재 칸이 기다리는 상태가 아니어서 차례를 넘길 수 없습니다.");
        }
        documentHistoryMapper.insert(new DocumentHistoryInsert(documentId, submissionRound, result.history(), null));
    }

    public void saveApprovedStep(Document document, ApprovalLineStep approvedStep) {
        int approvedRows = approvalLineMapper.updateApproved(
                new ApprovalLineProcessedUpdate(document.getDocumentId(), document.getSubmissionRound(), approvedStep));
        if (approvedRows != 1) {
            throw new BusinessException(ErrorCode.NOT_APPROVAL_TURN);
        }
    }

    public void saveCompletion(Document document, FinalApproval finalApproval) {
        if (document.getStatus() != DocumentStatus.COMPLETED) {
            throw new IllegalStateException("완료한 문서만 완료로 저장할 수 있습니다.");
        }
        long documentId = document.getDocumentId();
        int submissionRound = document.getSubmissionRound();
        updateCompletedDocument(document);
        String contentHash = documentVersionMapper.findContentHash(documentId, submissionRound)
                .orElseThrow(() -> new IllegalStateException("이번 회차 확정본의 지문을 찾을 수 없습니다."));
        documentHistoryMapper.insert(
                new DocumentHistoryInsert(documentId, submissionRound, finalApproval.history(), contentHash));
    }

    private void updateCompletedDocument(Document document) {
        int updatedRows = documentMapper.updateCompletion(new DocumentCompletedUpdate(document));
        if (updatedRows != 1) {
            throw new BusinessException(ErrorCode.DOCUMENT_VERSION_CONFLICT);
        }
    }

    public void saveRejection(Document document, RejectionResult result) {
        if (document.getStatus() != DocumentStatus.REJECTED) {
            throw new IllegalStateException("반려한 문서만 반려로 저장할 수 있습니다.");
        }
        long documentId = document.getDocumentId();
        int submissionRound = document.getSubmissionRound();
        int rejectedRows = approvalLineMapper.updateRejected(
                new ApprovalLineProcessedUpdate(documentId, submissionRound, result.rejectedStep()));
        if (rejectedRows != 1) {
            throw new BusinessException(ErrorCode.NOT_APPROVAL_TURN);
        }
        int stoppedRows = approvalLineMapper.updateStopped(new ApprovalLineStoppedUpdate(documentId, submissionRound));
        if (stoppedRows != result.stoppedSteps().size()) {
            throw new IllegalStateException("중단할 결재 칸 수와 실제로 중단한 칸 수가 다릅니다. 문서 id = %d, 회차 = %d"
                    .formatted(documentId, submissionRound));
        }
        updateRejectedDocument(document);
        documentHistoryMapper.insert(new DocumentHistoryInsert(documentId, submissionRound, result.history(), null));
    }

    private void updateRejectedDocument(Document document) {
        int updatedRows = documentMapper.updateRejection(new DocumentRejectedUpdate(document));
        if (updatedRows != 1) {
            throw new BusinessException(ErrorCode.DOCUMENT_VERSION_CONFLICT);
        }
    }

    public void saveWithdrawal(Document document, WithdrawalResult result) {
        if (document.getStatus() != DocumentStatus.DRAFT) {
            throw new IllegalStateException("회수한 문서만 회수로 저장할 수 있습니다.");
        }
        long documentId = document.getDocumentId();
        int submissionRound = document.getSubmissionRound();
        int stoppedRows = approvalLineMapper.updateStoppedForWithdrawal(
                new ApprovalLineStoppedUpdate(documentId, submissionRound));
        if (stoppedRows != result.stoppedSteps().size()) {
            throw new IllegalStateException("회수로 중단할 결재 칸 수와 실제로 중단한 칸 수가 다릅니다. 문서 id = %d, 회차 = %d"
                    .formatted(documentId, submissionRound));
        }
        updateWithdrawnDocument(document);
        documentHistoryMapper.insert(new DocumentHistoryInsert(documentId, submissionRound, result.history()));
    }

    private void updateWithdrawnDocument(Document document) {
        int updatedRows = documentMapper.updateWithdrawal(new DocumentWithdrawnUpdate(document));
        if (updatedRows != 1) {
            throw new BusinessException(ErrorCode.DOCUMENT_VERSION_CONFLICT);
        }
    }

    public Optional<LocalDateTime> findLastViewedAt(long documentId, Integer submissionRound, long accountId) {
        return documentViewLogMapper.findLastViewedAt(documentId, submissionRound, accountId);
    }

    public void saveViewLog(Document document, DocumentViewLog documentViewLog) {
        documentViewLogMapper.insert(new DocumentViewLogInsert(document.getDocumentId(), documentViewLog));
    }
}
