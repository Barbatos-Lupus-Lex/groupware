package com.groupware.document.web;

import com.groupware.account.AuthenticatedAccount;
import com.groupware.document.service.box.DocumentBoxService;
import com.groupware.document.service.box.DocumentPage;
import com.groupware.document.service.box.MyDocumentItem;
import com.groupware.document.service.box.PageQuery;
import com.groupware.document.service.box.PendingApprovalItem;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class DocumentBoxController {

    private final DocumentBoxService documentBoxService;

    @GetMapping("/api/approvals/pending")
    DocumentPage<PendingApprovalItem> pendingApprovals(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @Valid PageQuery pageQuery
    ) {
        return documentBoxService.pendingApprovals(authenticatedAccount.accountId(), pageQuery);
    }

    @GetMapping("/api/documents/mine")
    DocumentPage<MyDocumentItem> myDocuments(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @Valid PageQuery pageQuery
    ) {
        return documentBoxService.myDocuments(authenticatedAccount.accountId(), pageQuery);
    }
}
