package com.groupware.document.web;

import com.groupware.account.AuthenticatedAccount;
import com.groupware.document.service.box.DocumentBoxService;
import com.groupware.document.service.box.DocumentPage;
import com.groupware.document.service.box.MyDocumentItem;
import com.groupware.document.service.box.MyDocumentSummary;
import com.groupware.document.service.box.PageQuery;
import com.groupware.document.service.box.PendingApprovalPage;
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
    PendingApprovalPage pendingApprovals(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @Valid PageQuery pageQuery
    ) {
        return documentBoxService.pendingApprovals(authenticatedAccount.accountId(), pageQuery);
    }

    //내 문서 조회 컨트롤러
    @GetMapping("/api/documents/mine")
    DocumentPage<MyDocumentItem> myDocuments(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @Valid PageQuery pageQuery
    ) {
        return documentBoxService.myDocuments(authenticatedAccount.accountId(), pageQuery);
    }

    @GetMapping("/api/documents/mine/summary")
    MyDocumentSummary myDocumentSummary(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount
    ) {
        return documentBoxService.myDocumentSummary(authenticatedAccount.accountId());
    }
}
