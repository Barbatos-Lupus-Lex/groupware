package com.groupware.document.service.submit;

import com.groupware.account.AuthenticatedAccount;

public record SubmitDocumentCommand(
        long accountId,
        long loginHistoryId,
        long documentId,
        int version
) {
    public SubmitDocumentCommand(AuthenticatedAccount authenticatedAccount, long documentId, SubmitDocumentRequest request) {
        this(authenticatedAccount.accountId(), authenticatedAccount.loginHistoryId(), documentId, request.version());
    }
}
