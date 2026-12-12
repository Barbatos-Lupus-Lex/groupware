package com.groupware.document;

import com.groupware.account.AuthenticatedAccount;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentDraftService documentDraftService;

    @PostMapping("/api/documents")
    @ResponseStatus(HttpStatus.CREATED)
    public DraftCreatedResponse createDraft(
            @AuthenticationPrincipal AuthenticatedAccount authenticatedAccount,
            @Valid @RequestBody CreateDraftRequest request
            ) {
        return documentDraftService.createDraft(authenticatedAccount.accountId(), request);
    }
}
