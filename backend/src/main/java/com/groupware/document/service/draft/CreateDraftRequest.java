package com.groupware.document.service.draft;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateDraftRequest(

        @NotNull
        Long formId,

        @NotBlank
        @Size(max = 200)
        String title,

        @NotNull
        @Valid
        WorkingContent workingContent,

        boolean urgent
) {
    public CreateDraftRequest {
        if (title != null) {
            title = title.strip();
        }
    }
}

