package com.groupware.document.persistence;

import com.groupware.document.domain.DocumentSnapshot;
import com.groupware.document.domain.code.DocumentStatus;

import java.time.LocalDateTime;

/**
 * document 테이블에서 읽은 한 줄, 리포지토리가 Document.restore로 도메인 객체를 만든다.
 */
record DocumentRow(
        long documentId,
        DocumentStatus documentStatus,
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
    DocumentSnapshot toSnapshot() {
        return new DocumentSnapshot(documentId, documentStatus, formVersionId, title, drafterEmployeeId,
                disclosureScopeType, urgent, body, workingSavedAt, version, submissionRound, draftDepartmentId,
                managingDepartmentId, lastSubmittedAt);
    }
}
