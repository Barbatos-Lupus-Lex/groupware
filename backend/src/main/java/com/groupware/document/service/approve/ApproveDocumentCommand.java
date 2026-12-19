package com.groupware.document.service.approve;

import com.groupware.account.AuthenticatedAccount;

public record ApproveDocumentCommand(
        long accountId,
        long loginHistoryId,
        long documentId,
        int submissionRound,
        String opinion
) {
    public ApproveDocumentCommand(AuthenticatedAccount authenticatedAccount, long documentId,
                                  ApproveDocumentRequest request) {
        this(authenticatedAccount.accountId(), authenticatedAccount.loginHistoryId(), documentId,
                request.submissionRound(), request.opinion());
    }
}
