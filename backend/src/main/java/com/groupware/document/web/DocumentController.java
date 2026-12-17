package com.groupware.document.web;

import com.groupware.account.AuthenticatedAccount;
import com.groupware.document.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
class DocumentController {

    private final DocumentDraftService documentDraftService;
    private final DocumentSubmitService documentSubmitService;
    private final DocumentApproveService documentApproveService;
    private final DocumentRejectService documentRejectService;

    @PostMapping("/api/documents")
    @ResponseStatus(HttpStatus.CREATED)
    DraftCreatedResponse createDraft(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @Valid @RequestBody CreateDraftRequest request
    ) {
        return documentDraftService.createDraft(authenticatedAccount.accountId(), request);
    }

    @PutMapping("/api/documents/{documentId}")
    DraftUpdatedResponse updateDraft(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @PathVariable long documentId,
            @Valid @RequestBody UpdateDraftRequest request
    ) {
        return documentDraftService.updateDraft(authenticatedAccount.accountId(), documentId, request);
    }

    @PostMapping("/api/documents/{documentId}/submit")
    DocumentSubmittedResponse submit(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @PathVariable long documentId,
            @Valid @RequestBody SubmitDocumentRequest request
    ) {
        return documentSubmitService.submit(new SubmitDocumentCommand(authenticatedAccount, documentId, request));
    }

    @PostMapping("/api/documents/{documentId}/approve")
    DocumentApprovedResponse approve(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @PathVariable long documentId,
            @Valid @RequestBody ApproveDocumentRequest request
    ) {
        return documentApproveService.approve(new ApproveDocumentCommand(authenticatedAccount, documentId, request));
    }

    @PostMapping("/api/documents/{documentId}/reject")
    DocumentRejectedResponse reject(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @PathVariable long documentId,
            @Valid @RequestBody RejectDocumentRequest request
    ) {
        return documentRejectService.reject(new RejectDocumentCommand(authenticatedAccount, documentId, request));
    }
}
