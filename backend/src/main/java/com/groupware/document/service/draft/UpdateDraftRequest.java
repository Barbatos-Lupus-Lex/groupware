package com.groupware.document.service.draft;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateDraftRequest(
        @NotBlank
        @Size(max = 200)
        String title,

        @NotNull
        @Valid
        WorkingContent workingContent,

        boolean urgent,

        @NotNull
        Integer version
) {
    public UpdateDraftRequest {
        if (title != null) {
            title = title.strip();
        }
    }
}
