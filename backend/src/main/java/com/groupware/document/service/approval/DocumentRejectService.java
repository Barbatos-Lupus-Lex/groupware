package com.groupware.document.service.approval;

import com.groupware.account.AuthenticatedAccount;
import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.process.ApprovalProcess;
import com.groupware.document.domain.Document;
import com.groupware.document.domain.process.RejectionResult;
import com.groupware.document.persistence.DocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class DocumentRejectService {

    private final ApprovalProcessFactory approvalProcessFactory;
    private final DocumentRepository documentRepository;
    private final Clock clock;

    @Transactional
    public DocumentRejectedResponse reject(AuthenticatedAccount authenticatedAccount, long documentId,
                                           RejectDocumentRequest request) {
        LocalDateTime rejectedAt = LocalDateTime.now(clock);
        Document document = getDocument(documentId);
        ApprovalProcess process = approvalProcessFactory.create(document, authenticatedAccount.accountId(),
                request.submissionRound(), request.opinion(), rejectedAt);
        RejectionResult result = document.reject(process, authenticatedAccount.loginHistoryId());
        documentRepository.saveRejection(document, result);
        return new DocumentRejectedResponse(document.getDocumentId(), document.getStatus(),
                document.getSubmissionRound());
    }

    private Document getDocument(long documentId) {
        return documentRepository.findWithCurrentRoundForUpdate(documentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DOCUMENT_NOT_FOUND));
    }
}
