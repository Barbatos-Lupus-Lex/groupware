package com.groupware.document.service.withdraw;

import com.groupware.account.AuthenticatedAccount;

public record WithdrawDocumentCommand(
        long accountId,
        long loginHistoryId,
        long documentId,
        int submissionRound,
        String reason
) {
    public WithdrawDocumentCommand(AuthenticatedAccount authenticatedAccount, long documentId,
                                   WithdrawDocumentRequest request) {
        this(authenticatedAccount.accountId(), authenticatedAccount.loginHistoryId(), documentId,
                request.submissionRound(), request.reason());
    }
}
