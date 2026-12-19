package com.groupware.document.service.reject;

import com.groupware.account.AuthenticatedAccount;

public record RejectDocumentCommand(
        long accountId,
        long loginHistoryId,
        long documentId,
        int submissionRound,
        String opinion
) {
    public RejectDocumentCommand(AuthenticatedAccount authenticatedAccount, long documentId,
                                 RejectDocumentRequest request) {
        this(authenticatedAccount.accountId(), authenticatedAccount.loginHistoryId(), documentId,
                request.submissionRound(), request.opinion());
    }
}
