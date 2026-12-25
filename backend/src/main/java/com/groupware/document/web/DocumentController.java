package com.groupware.document.web;

import com.groupware.account.AuthenticatedAccount;
import com.groupware.document.service.approval.ApproveDocumentRequest;
import com.groupware.document.service.approval.DocumentApproveService;
import com.groupware.document.service.approval.DocumentApprovedResponse;
import com.groupware.document.service.draft.*;
import com.groupware.document.service.approval.DocumentRejectService;
import com.groupware.document.service.approval.DocumentRejectedResponse;
import com.groupware.document.service.approval.RejectDocumentRequest;
import com.groupware.document.service.submit.ApprovalLinePreviewResponse;
import com.groupware.document.service.submit.DocumentSubmitService;
import com.groupware.document.service.submit.DocumentSubmittedResponse;
import com.groupware.document.service.submit.SubmitDocumentRequest;
import com.groupware.document.service.view.DocumentViewResponse;
import com.groupware.document.service.view.DocumentViewService;
import com.groupware.document.service.withdraw.DocumentWithdrawService;
import com.groupware.document.service.withdraw.DocumentWithdrawnResponse;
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

    //기안생성
    @PostMapping("/api/documents")
    @ResponseStatus(HttpStatus.CREATED)
    DraftCreatedResponse createDraft(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @Valid @RequestBody CreateDraftRequest request
    ) {
        return documentDraftService.createDraft(authenticatedAccount.accountId(), request);
    }

    //문서보기
    @GetMapping("/api/documents/{documentId}")
    DocumentViewResponse view(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @PathVariable long documentId
    ) {
        return documentViewService.view(authenticatedAccount.accountId(), documentId);
    }
    //내 문서 목록에서 1건을 조회할 때 사용되는 컨트롤러
    @GetMapping("/api/documents/{documentId}/draft")
    DraftResponse findDraft(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @PathVariable long documentId
    ) {
        return documentDraftService.findDraft(authenticatedAccount.accountId(), documentId);
    }

    //결재선 미리보기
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
    //상신 핵심 코드
    @PostMapping("/api/documents/{documentId}/submit")
    DocumentSubmittedResponse submit(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @PathVariable long documentId,
            @Valid @RequestBody SubmitDocumentRequest request
    ) {
        return documentSubmitService.submit(authenticatedAccount, documentId, request);
    }

    @PostMapping("/api/documents/{documentId}/resubmit")
    DocumentSubmittedResponse resubmit(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @PathVariable long documentId,
            @Valid @RequestBody SubmitDocumentRequest request
    ) {
        return documentSubmitService.resubmit(authenticatedAccount, documentId, request);
    }

    @PostMapping("/api/documents/{documentId}/approve")
    DocumentApprovedResponse approve(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @PathVariable long documentId,
            @Valid @RequestBody ApproveDocumentRequest request
    ) {
        return documentApproveService.approve(authenticatedAccount, documentId, request);
    }

    @PostMapping("/api/documents/{documentId}/reject")
    DocumentRejectedResponse reject(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @PathVariable long documentId,
            @Valid @RequestBody RejectDocumentRequest request
    ) {
        return documentRejectService.reject(authenticatedAccount, documentId, request);
    }

    //회수
    @PostMapping("/api/documents/{documentId}/withdraw")
    DocumentWithdrawnResponse withdraw(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @PathVariable long documentId,
            @Valid @RequestBody WithdrawDocumentRequest request
    ) {
        return documentWithdrawService.withdraw(authenticatedAccount, documentId, request);
    }
}
