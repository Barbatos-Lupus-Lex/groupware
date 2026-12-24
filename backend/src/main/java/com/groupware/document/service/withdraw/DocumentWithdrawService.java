package com.groupware.document.service.withdraw;

import com.groupware.account.AccountQueryService;
import com.groupware.account.AuthenticatedAccount;
import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.Document;
import com.groupware.document.domain.process.Withdrawal;
import com.groupware.document.domain.process.WithdrawalResult;
import com.groupware.document.persistence.DocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class DocumentWithdrawService {

    private final AccountQueryService accountQueryService;
    private final DocumentRepository documentRepository;
    private final Clock clock;

    @Transactional
    public DocumentWithdrawnResponse withdraw(AuthenticatedAccount authenticatedAccount, long documentId,
                                              WithdrawDocumentRequest request) {
        LocalDateTime withdrawnAt = LocalDateTime.now(clock);
        Document document = getDocument(documentId);
        long employeeId = findEmployeeId(authenticatedAccount.accountId());
        Withdrawal withdrawal = new Withdrawal(employeeId, request.submissionRound(), request.reason(), withdrawnAt);
        WithdrawalResult result = document.withdraw(withdrawal, authenticatedAccount.loginHistoryId());
        documentRepository.saveWithdrawal(document, result);
        return new DocumentWithdrawnResponse(document.getDocumentId(), document.getStatus(),
                document.getSubmissionRound());
    }

    private Document getDocument(long documentId) {
        return documentRepository.findWithCurrentRoundForUpdate(documentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DOCUMENT_NOT_FOUND));
    }

    private long findEmployeeId(long accountId) {
        return accountQueryService.findEmployeeIdByAccountId(accountId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DOCUMENT_NOT_FOUND));
    }
}
