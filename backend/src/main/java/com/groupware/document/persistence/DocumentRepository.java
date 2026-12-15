package com.groupware.document.persistence;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.ApprovalLineStep;
import com.groupware.document.domain.Document;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class DocumentRepository {

    private final DocumentMapper documentMapper;
    private final DocumentVersionMapper documentVersionMapper;
    private final ApprovalLineMapper approvalLineMapper;
    private final DocumentHistoryMapper documentHistoryMapper;

    public Long save(Document document) {
        documentMapper.insert(document);
        return document.getDocumentId();
    }

    // 문서 레코드에 락을 건다.
    public Optional<Document> findById(long documentId) {
        return documentMapper.findById(documentId)
                .map(row -> toDocument(row));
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
}
