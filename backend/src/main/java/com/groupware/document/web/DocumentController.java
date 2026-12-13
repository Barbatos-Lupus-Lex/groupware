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
}
