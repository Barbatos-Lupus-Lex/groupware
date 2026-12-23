package com.groupware.document.web;

import com.groupware.account.AuthenticatedAccount;
import com.groupware.document.service.approve.ApproveDocumentCommand;
import com.groupware.document.service.approve.ApproveDocumentRequest;
import com.groupware.document.service.approve.DocumentApproveService;
import com.groupware.document.service.approve.DocumentApprovedResponse;
import com.groupware.document.service.draft.*;
import com.groupware.document.service.reject.DocumentRejectService;
import com.groupware.document.service.reject.DocumentRejectedResponse;
import com.groupware.document.service.reject.RejectDocumentCommand;
import com.groupware.document.service.reject.RejectDocumentRequest;
import com.groupware.document.service.submit.ApprovalLinePreviewResponse;
import com.groupware.document.service.submit.DocumentSubmitService;
import com.groupware.document.service.submit.DocumentSubmittedResponse;
import com.groupware.document.service.submit.SubmitDocumentCommand;
import com.groupware.document.service.submit.SubmitDocumentRequest;
import com.groupware.document.service.view.DocumentViewResponse;
import com.groupware.document.service.view.DocumentViewService;
import com.groupware.document.service.withdraw.DocumentWithdrawService;
import com.groupware.document.service.withdraw.DocumentWithdrawnResponse;
import com.groupware.document.service.withdraw.WithdrawDocumentCommand;
import com.groupware.document.service.withdraw.WithdrawDocumentRequest;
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
    private final DocumentWithdrawService documentWithdrawService;
    private final DocumentViewService documentViewService;

    @PostMapping("/api/documents")
    @ResponseStatus(HttpStatus.CREATED)
    DraftCreatedResponse createDraft(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @Valid @RequestBody CreateDraftRequest request
    ) {
        return documentDraftService.createDraft(authenticatedAccount.accountId(), request);
    }

    @GetMapping("/api/documents/{documentId}")
    DocumentViewResponse view(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @PathVariable long documentId
    ) {
        return documentViewService.view(authenticatedAccount.accountId(), documentId);
    }

    @GetMapping("/api/documents/{documentId}/draft")
    DraftResponse findDraft(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @PathVariable long documentId
    ) {
        return documentDraftService.findDraft(authenticatedAccount.accountId(), documentId);
    }

    @GetMapping("/api/documents/{documentId}/approval-line-preview")
    ApprovalLinePreviewResponse previewApprovalLine(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @PathVariable long documentId
    ) {
        return documentSubmitService.preview(authenticatedAccount.accountId(), documentId);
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

    @PostMapping("/api/documents/{documentId}/resubmit")
    DocumentSubmittedResponse resubmit(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @PathVariable long documentId,
            @Valid @RequestBody SubmitDocumentRequest request
    ) {
        return documentSubmitService.resubmit(new SubmitDocumentCommand(authenticatedAccount, documentId, request));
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

    @PostMapping("/api/documents/{documentId}/withdraw")
    DocumentWithdrawnResponse withdraw(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @PathVariable long documentId,
            @Valid @RequestBody WithdrawDocumentRequest request
    ) {
        return documentWithdrawService.withdraw(new WithdrawDocumentCommand(authenticatedAccount, documentId, request));
    }
}
