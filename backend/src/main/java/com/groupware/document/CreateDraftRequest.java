package com.groupware.document;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record CreateDraftRequest(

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
    CreateDraftRequest {
        if (title != null) {
            title = title.strip();
        }
    }
}

